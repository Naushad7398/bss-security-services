package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.ResetPasswordRequest;
import com.bss.security.dto.response.PasswordResetMessageResponse;
import com.bss.security.dto.response.VerifyOtpResponse;
import com.bss.security.entity.PasswordResetRateLimit;
import com.bss.security.entity.PasswordResetToken;
import com.bss.security.entity.User;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.TooManyRequestsException;
import com.bss.security.repository.PasswordResetRateLimitRepository;
import com.bss.security.repository.PasswordResetTokenRepository;
import com.bss.security.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class ForgotPasswordService {

    private static final Logger logger = LoggerFactory.getLogger(ForgotPasswordService.class);

    public static final String GENERIC_OTP_RESPONSE =
            "If an account exists with this email address, a verification code has been sent.";
    public static final String GENERIC_PASSWORD_RESET_SUCCESS = "Password reset successfully.";

    public static final int OTP_VALIDITY_SECONDS = 300;        // 5 minutes
    public static final int RESET_TOKEN_VALIDITY_SECONDS = 600; // 10 minutes
    public static final int RESEND_COOLDOWN_SECONDS = 60;
    public static final int MAX_VERIFICATION_ATTEMPTS = 5;
    public static final int MIN_PASSWORD_LENGTH = 15;
    public static final int BCRYPT_MAX_UTF8_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordResetRateLimitRepository rateLimitRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final byte[] otpSecretKeyBytes;
    private final int maxAccountRequestsPerWindow;
    private final int maxIpRequestsPerWindow;
    private final int maxIpVerifyAttemptsPerWindow;
    private final int rateWindowMinutes;
    private final SecureRandom secureRandom = new SecureRandom();

    public ForgotPasswordService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordResetRateLimitRepository rateLimitRepository,
            EmailService emailService,
            PasswordEncoder passwordEncoder,
            Clock attendanceClock,
            @Value("${app.otp.secret:bss-dev-only-change-in-production-otp-hmac-secret}") String otpSecret,
            @Value("${app.otp.rate-limit.max-account-requests:5}") int maxAccountRequestsPerWindow,
            @Value("${app.otp.rate-limit.max-ip-requests:15}") int maxIpRequestsPerWindow,
            @Value("${app.otp.rate-limit.max-ip-verify-attempts:25}") int maxIpVerifyAttemptsPerWindow,
            @Value("${app.otp.rate-limit.window-minutes:30}") int rateWindowMinutes) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.rateLimitRepository = rateLimitRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.clock = attendanceClock;
        if (!StringUtils.hasText(otpSecret)) {
            throw new IllegalStateException("OTP HMAC secret must not be empty");
        }
        this.otpSecretKeyBytes = sha256Bytes(otpSecret);
        this.maxAccountRequestsPerWindow = maxAccountRequestsPerWindow;
        this.maxIpRequestsPerWindow = maxIpRequestsPerWindow;
        this.maxIpVerifyAttemptsPerWindow = maxIpVerifyAttemptsPerWindow;
        this.rateWindowMinutes = rateWindowMinutes;
    }

    @Transactional(noRollbackFor = {BadRequestException.class, TooManyRequestsException.class})
    public PasswordResetMessageResponse requestPasswordResetOtp(String rawEmail, String ipAddress) {
        return handleOtpIssueRequest(rawEmail, ipAddress, false);
    }

    @Transactional(noRollbackFor = {BadRequestException.class, TooManyRequestsException.class})
    public PasswordResetMessageResponse resendOtp(String rawEmail, String ipAddress) {
        return handleOtpIssueRequest(rawEmail, ipAddress, true);
    }

    private PasswordResetMessageResponse handleOtpIssueRequest(
            String rawEmail, String ipAddress, boolean strictCooldownError) {

        String normalizedEmail = normalizeEmail(rawEmail);
        String normalizedIp = normalizeIp(ipAddress);
        LocalDateTime now = nowIst();

        PasswordResetRateLimit accRate = loadOrResetWindow("ACC:" + hmacHex("RATE_ACC", normalizedEmail), "ACCOUNT", now);
        PasswordResetRateLimit ipRate = loadOrResetWindow("IP:" + hmacHex("RATE_IP", normalizedIp), "IP", now);

        // Enforce verification-abuse lock uniformly (resends MUST NOT reset failed-attempt limits)
        if (accRate.getBlockedUntil() != null && now.isBefore(accRate.getBlockedUntil())) {
            throw new TooManyRequestsException(
                    "Too many failed verification attempts. Please wait before requesting another verification code.");
        }
        if (accRate.getFailedVerifyAttempts() >= MAX_VERIFICATION_ATTEMPTS) {
            accRate.setBlockedUntil(now.plusMinutes(rateWindowMinutes));
            rateLimitRepository.saveAndFlush(accRate);
            throw new TooManyRequestsException(
                    "Maximum verification attempts exceeded. Please wait before requesting another verification code.");
        }

        // Enforce per-IP and per-account request caps before user lookup (prevents enumeration)
        if (ipRate.getRequestCount() >= maxIpRequestsPerWindow) {
            throw new TooManyRequestsException(
                    "Too many password reset requests from this network address. Please try again later.");
        }
        if (accRate.getRequestCount() >= maxAccountRequestsPerWindow) {
            throw new TooManyRequestsException(
                    "Maximum OTP request limit reached for this account window. Please try again later.");
        }

        // Check 60-second resend cooldown using keyed account rate state (works uniformly for registered & unregistered)
        if (accRate.getLastOtpSentAt() != null) {
            long elapsedSeconds = Duration.between(accRate.getLastOtpSentAt(), now).getSeconds();
            if (elapsedSeconds < RESEND_COOLDOWN_SECONDS) {
                long remaining = RESEND_COOLDOWN_SECONDS - Math.max(0, elapsedSeconds);
                accRate.setRequestCount(accRate.getRequestCount() + 1);
                rateLimitRepository.saveAndFlush(accRate);
                ipRate.setRequestCount(ipRate.getRequestCount() + 1);
                rateLimitRepository.saveAndFlush(ipRate);
                if (strictCooldownError) {
                    throw new TooManyRequestsException(
                            "Please wait " + remaining + " seconds before requesting a new verification code.");
                }
                return new PasswordResetMessageResponse(GENERIC_OTP_RESPONSE);
            }
        }

        // Record quota consumption regardless of registration status (prevents account enumeration & resend resets)
        accRate.setRequestCount(accRate.getRequestCount() + 1);
        accRate.setLastOtpSentAt(now);
        rateLimitRepository.saveAndFlush(accRate);

        ipRate.setRequestCount(ipRate.getRequestCount() + 1);
        rateLimitRepository.saveAndFlush(ipRate);

        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isPresent() && userOpt.get().isEnabled()) {
            User user = userOpt.get();

            // Invalidate all previous outstanding OTPs / reset tokens cleanly
            tokenRepository.invalidateAllActiveForUser(user.getId(), now);

            String otp = generateSixDigitOtp();
            String otpHash = hashOtp(user.getId(), now, otp);

            PasswordResetToken token = new PasswordResetToken();
            token.setUser(user);
            token.setOtpHash(otpHash);
            token.setOtpGeneratedAt(now);
            token.setOtpExpiresAt(now.plusSeconds(OTP_VALIDITY_SECONDS));
            token.setVerificationAttempts(0);
            token.setVerified(false);
            token.setUsed(false);
            token.setInvalidated(false);
            token.setPurpose(PasswordResetToken.PURPOSE_PASSWORD_RESET);
            token.setRequestIp(truncateIp(normalizedIp));

            tokenRepository.saveAndFlush(token);

            // Dispatch OTP strictly via email (never logged or returned)
            emailService.sendPasswordResetOtpEmail(user.getEmail(), user.getFullName(), otp);
        }

        return new PasswordResetMessageResponse(GENERIC_OTP_RESPONSE);
    }

    @Transactional(noRollbackFor = {BadRequestException.class, TooManyRequestsException.class})
    public VerifyOtpResponse verifyOtp(String rawEmail, String rawOtp, String ipAddress) {
        String normalizedEmail = normalizeEmail(rawEmail);
        String normalizedOtp = rawOtp != null ? rawOtp.trim() : "";
        String normalizedIp = normalizeIp(ipAddress);
        LocalDateTime now = nowIst();

        PasswordResetRateLimit accRate = loadOrResetWindow("ACC:" + hmacHex("RATE_ACC", normalizedEmail), "ACCOUNT", now);
        PasswordResetRateLimit ipRate = loadOrResetWindow("IP:" + hmacHex("RATE_IP", normalizedIp), "IP", now);

        if (ipRate.getFailedVerifyAttempts() >= maxIpVerifyAttemptsPerWindow) {
            throw new TooManyRequestsException(
                    "Too many failed verification attempts from this IP address. Please try again later.");
        }
        if (accRate.getBlockedUntil() != null && now.isBefore(accRate.getBlockedUntil())) {
            throw new TooManyRequestsException(
                    "Maximum verification attempts exceeded. Please wait before trying again.");
        }

        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isEmpty() || !userOpt.get().isEnabled()) {
            recordFailedVerifyAttempt(accRate, ipRate, now);
            throw new BadRequestException("Invalid or expired verification code.");
        }

        User user = userOpt.get();
        Optional<PasswordResetToken> tokenOpt = tokenRepository.findTopByUserIdOrderByCreatedAtDescIdDesc(user.getId());
        if (tokenOpt.isEmpty()) {
            recordFailedVerifyAttempt(accRate, ipRate, now);
            throw new BadRequestException("Invalid or expired verification code.");
        }

        PasswordResetToken token = tokenOpt.get();
        if (token.isInvalidated() || token.isVerified() || token.isUsed()) {
            recordFailedVerifyAttempt(accRate, ipRate, now);
            throw new BadRequestException("Verification code has already been used or invalidated. Please request a new code.");
        }

        if (!now.isBefore(token.getOtpExpiresAt())) {
            token.setInvalidated(true);
            tokenRepository.saveAndFlush(token);
            throw new BadRequestException("Verification code has expired. Please request a new verification code.");
        }

        // Enforce max 5 attempts both per-token AND cumulatively across resends in window
        if (token.getVerificationAttempts() >= MAX_VERIFICATION_ATTEMPTS
                || accRate.getFailedVerifyAttempts() >= MAX_VERIFICATION_ATTEMPTS) {
            token.setInvalidated(true);
            tokenRepository.saveAndFlush(token);
            accRate.setBlockedUntil(now.plusMinutes(rateWindowMinutes));
            rateLimitRepository.saveAndFlush(accRate);
            throw new TooManyRequestsException(
                    "Maximum verification attempts exceeded. Please request a new verification code later.");
        }

        String candidateHash = hashOtp(user.getId(), token.getOtpGeneratedAt(), normalizedOtp);
        boolean matches = constantTimeEquals(token.getOtpHash(), candidateHash);
        if (!matches) {
            token.setVerificationAttempts(token.getVerificationAttempts() + 1);
            int cumulativeFailed = accRate.getFailedVerifyAttempts() + 1;
            accRate.setFailedVerifyAttempts(cumulativeFailed);
            ipRate.setFailedVerifyAttempts(ipRate.getFailedVerifyAttempts() + 1);

            if (token.getVerificationAttempts() >= MAX_VERIFICATION_ATTEMPTS
                    || cumulativeFailed >= MAX_VERIFICATION_ATTEMPTS) {
                token.setInvalidated(true);
                accRate.setBlockedUntil(now.plusMinutes(rateWindowMinutes));
                tokenRepository.saveAndFlush(token);
                rateLimitRepository.saveAndFlush(accRate);
                rateLimitRepository.saveAndFlush(ipRate);
                throw new TooManyRequestsException(
                        "Maximum verification attempts exceeded. Please try again later.");
            }

            int remaining = Math.min(
                    MAX_VERIFICATION_ATTEMPTS - token.getVerificationAttempts(),
                    MAX_VERIFICATION_ATTEMPTS - cumulativeFailed);
            tokenRepository.saveAndFlush(token);
            rateLimitRepository.saveAndFlush(accRate);
            rateLimitRepository.saveAndFlush(ipRate);
            throw new BadRequestException(
                    "Invalid verification code. " + remaining + " attempt(s) remaining.");
        }

        // OTP matched: consume OTP single-use status and issue short-lived single-use cryptographic reset token
        String rawResetToken = generateResetToken();
        token.setVerified(true);
        token.setVerifiedAt(now);
        token.setResetTokenHash(hashResetToken(rawResetToken));
        token.setResetTokenExpiresAt(now.plusSeconds(RESET_TOKEN_VALIDITY_SECONDS));
        tokenRepository.saveAndFlush(token);

        return new VerifyOtpResponse(
                true,
                rawResetToken,
                RESET_TOKEN_VALIDITY_SECONDS,
                "Verification code confirmed. Enter your new password.");
    }

    @Transactional
    public PasswordResetMessageResponse resetPassword(ResetPasswordRequest request, String ipAddress) {
        String newPassword = request.getNewPassword();
        String confirmPassword = request.getConfirmPassword();

        validatePasswordRules(newPassword, confirmPassword);

        String resetTokenHash = hashResetToken(request.getResetToken().trim());
        LocalDateTime now = nowIst();

        PasswordResetToken token = tokenRepository.findByResetTokenHashWithUser(resetTokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token."));

        if (!token.isVerified()
                || token.isUsed()
                || token.isInvalidated()
                || !PasswordResetToken.PURPOSE_PASSWORD_RESET.equals(token.getPurpose())
                || token.getResetTokenExpiresAt() == null
                || !now.isBefore(token.getResetTokenExpiresAt())) {
            throw new BadRequestException("Invalid or expired password reset token.");
        }

        User user = token.getUser();
        if (user == null || !user.isEnabled()) {
            throw new BadRequestException("User account is not eligible for password reset.");
        }

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BadRequestException("New password must be different from your current password.");
        }

        // Atomically consume reset token at DB level to block concurrent reuse races
        int updated = tokenRepository.consumeValidResetToken(resetTokenHash, now);
        if (updated != 1) {
            throw new BadRequestException("Password reset token has already been used or expired.");
        }

        // Hash with BCrypt, update password, preserve role & status, and invalidate all prior JWTs
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.saveAndFlush(user);

        // Invalidate all remaining recovery tokens for this user
        tokenRepository.invalidateAllActiveForUser(user.getId(), now);

        // Clear account failure/cooldown state cleanly after confirmed reset
        String accKey = "ACC:" + hmacHex("RATE_ACC", normalizeEmail(user.getEmail()));
        rateLimitRepository.findByScopeKey(accKey).ifPresent(rate -> {
            rate.setFailedVerifyAttempts(0);
            rate.setBlockedUntil(null);
            rate.setRequestCount(0);
            rate.setLastOtpSentAt(null);
            rateLimitRepository.save(rate);
        });

        emailService.sendPasswordResetConfirmationEmail(user.getEmail(), user.getFullName(), now);
        return new PasswordResetMessageResponse(GENERIC_PASSWORD_RESET_SUCCESS);
    }

    @Scheduled(cron = "0 */30 * * * *", zone = "Asia/Kolkata")
    @Transactional
    public int purgeExpiredRecoveryRecords() {
        LocalDateTime now = nowIst();
        LocalDateTime tokenCutoff = now.minusHours(1);
        LocalDateTime rateCutoff = now.minusMinutes(rateWindowMinutes);

        int deletedTokens = tokenRepository.deleteExpiredOrCompletedTokens(tokenCutoff);
        int deletedRates = rateLimitRepository.deleteStaleWindows(rateCutoff, now);
        if (deletedTokens > 0 || deletedRates > 0) {
            logger.info("Purged {} expired password reset token(s) and {} stale rate limit window(s)",
                    deletedTokens, deletedRates);
        }
        return deletedTokens + deletedRates;
    }

    private void validatePasswordRules(String newPassword, String confirmPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw new BadRequestException("New password is required.");
        }
        if (newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new BadRequestException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
        int utf8ByteLength = newPassword.getBytes(StandardCharsets.UTF_8).length;
        if (utf8ByteLength > BCRYPT_MAX_UTF8_BYTES) {
            throw new BadRequestException(
                    "Password exceeds maximum supported BCrypt input length of " + BCRYPT_MAX_UTF8_BYTES + " UTF-8 bytes.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BadRequestException("New password and confirm password do not match.");
        }
    }

    private PasswordResetRateLimit loadOrResetWindow(String scopeKey, String scopeType, LocalDateTime now) {
        PasswordResetRateLimit rate = rateLimitRepository.findByScopeKey(scopeKey).orElse(null);
        if (rate == null) {
            PasswordResetRateLimit fresh = new PasswordResetRateLimit();
            fresh.setScopeKey(scopeKey);
            fresh.setScopeType(scopeType);
            fresh.setWindowStart(now);
            fresh.setRequestCount(0);
            fresh.setFailedVerifyAttempts(0);
            return rateLimitRepository.saveAndFlush(fresh);
        }

        boolean blockExpired = rate.getBlockedUntil() == null || !now.isBefore(rate.getBlockedUntil());
        if (now.isAfter(rate.getWindowStart().plusMinutes(rateWindowMinutes)) && blockExpired) {
            rate.setWindowStart(now);
            rate.setRequestCount(0);
            rate.setFailedVerifyAttempts(0);
            rate.setBlockedUntil(null);
            return rateLimitRepository.saveAndFlush(rate);
        }
        return rate;
    }

    private void recordFailedVerifyAttempt(
            PasswordResetRateLimit accRate, PasswordResetRateLimit ipRate, LocalDateTime now) {
        accRate.setFailedVerifyAttempts(accRate.getFailedVerifyAttempts() + 1);
        ipRate.setFailedVerifyAttempts(ipRate.getFailedVerifyAttempts() + 1);
        if (accRate.getFailedVerifyAttempts() >= MAX_VERIFICATION_ATTEMPTS) {
            accRate.setBlockedUntil(now.plusMinutes(rateWindowMinutes));
        }
        rateLimitRepository.saveAndFlush(accRate);
        rateLimitRepository.saveAndFlush(ipRate);
    }

    private String generateSixDigitOtp() {
        int code = secureRandom.nextInt(1_000_000);
        return String.format("%06d", code);
    }

    private String generateResetToken() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    private String hashOtp(Long userId, LocalDateTime generatedAt, String otp) {
        String formattedTs = generatedAt.truncatedTo(ChronoUnit.MILLIS)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"));
        return hmacHex("OTP:" + userId + ":" + formattedTs, otp);
    }

    private String hashResetToken(String rawResetToken) {
        return hmacHex("RESET:" + PasswordResetToken.PURPOSE_PASSWORD_RESET, rawResetToken);
    }

    private String hmacHex(String domain, String input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(otpSecretKeyBytes, "HmacSHA256"));
            byte[] payload = (domain + "|" + (input != null ? input : "")).getBytes(StandardCharsets.UTF_8);
            byte[] digest = mac.doFinal(payload);
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC computation failed", ex);
        }
    }

    private static byte[] sha256Bytes(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(raw.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private boolean constantTimeEquals(String expectedHex, String actualHex) {
        if (expectedHex == null || actualHex == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedHex.getBytes(StandardCharsets.UTF_8),
                actualHex.getBytes(StandardCharsets.UTF_8)
        );
    }

    private LocalDateTime nowIst() {
        return LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE)).truncatedTo(ChronoUnit.MILLIS);
    }

    private String normalizeEmail(String rawEmail) {
        if (!StringUtils.hasText(rawEmail)) {
            throw new BadRequestException("Email address is required.");
        }
        return rawEmail.trim().toLowerCase();
    }

    private String normalizeIp(String ipAddress) {
        if (!StringUtils.hasText(ipAddress)) {
            return "unknown";
        }
        return ipAddress.trim();
    }

    private String truncateIp(String ip) {
        return ip.length() <= 100 ? ip : ip.substring(0, 100);
    }
}
