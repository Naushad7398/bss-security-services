package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.ResetPasswordRequest;
import com.bss.security.dto.response.PasswordResetMessageResponse;
import com.bss.security.dto.response.VerifyOtpResponse;
import com.bss.security.entity.PasswordResetRateLimit;
import com.bss.security.entity.PasswordResetToken;
import com.bss.security.entity.Role;
import com.bss.security.entity.User;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.TooManyRequestsException;
import com.bss.security.repository.PasswordResetRateLimitRepository;
import com.bss.security.repository.PasswordResetTokenRepository;
import com.bss.security.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ForgotPasswordServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordResetTokenRepository tokenRepository;
    @Mock
    private PasswordResetRateLimitRepository rateLimitRepository;
    @Mock
    private EmailService emailService;

    private PasswordEncoder passwordEncoder;
    private Instant currentInstant;
    private MutableClock mutableClock;
    private ForgotPasswordService forgotPasswordService;

    private Map<String, PasswordResetRateLimit> rateStore;
    private List<PasswordResetToken> tokenStore;
    private User applicant;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        currentInstant = ZonedDateTime.of(2026, 12, 23, 12, 0, 0, 0, TimeConfig.IST_ZONE).toInstant();
        mutableClock = new MutableClock(currentInstant, TimeConfig.IST_ZONE);
        rateStore = new HashMap<>();
        tokenStore = new ArrayList<>();

        applicant = new User(
                "Applicant User",
                "app@bsssuraksha.com",
                "9876543210",
                passwordEncoder.encode("ExistingSecretPassphrase123"),
                Role.APPLICANT
        );
        applicant.setId(100L);
        applicant.setTokenVersion(0);

        lenient().when(rateLimitRepository.findByScopeKey(anyString())).thenAnswer(inv ->
                Optional.ofNullable(rateStore.get(inv.<String>getArgument(0))));
        lenient().when(rateLimitRepository.saveAndFlush(any(PasswordResetRateLimit.class))).thenAnswer(inv -> {
            PasswordResetRateLimit r = inv.getArgument(0);
            if (r.getId() == null) r.setId((long) rateStore.size() + 1);
            rateStore.put(r.getScopeKey(), r);
            return r;
        });

        lenient().when(tokenRepository.saveAndFlush(any(PasswordResetToken.class))).thenAnswer(inv -> {
            PasswordResetToken t = inv.getArgument(0);
            if (t.getId() == null) {
                t.setId((long) tokenStore.size() + 1);
                tokenStore.add(t);
            }
            return t;
        });
        lenient().when(tokenRepository.invalidateAllActiveForUser(eq(100L), any())).thenAnswer(inv -> {
            int count = 0;
            for (PasswordResetToken t : tokenStore) {
                if (t.getUser().getId().equals(100L) && !t.isInvalidated()) {
                    t.setInvalidated(true);
                    count++;
                }
            }
            return count;
        });
        lenient().when(tokenRepository.findTopByUserIdOrderByCreatedAtDescIdDesc(100L)).thenAnswer(inv -> {
            if (tokenStore.isEmpty()) return Optional.empty();
            return Optional.of(tokenStore.get(tokenStore.size() - 1));
        });
        lenient().when(tokenRepository.findByResetTokenHashWithUser(anyString())).thenAnswer(inv -> {
            String h = inv.getArgument(0);
            return tokenStore.stream().filter(t -> h.equals(t.getResetTokenHash())).findFirst();
        });
        lenient().when(tokenRepository.consumeValidResetToken(anyString(), any())).thenAnswer(inv -> {
            String h = inv.getArgument(0);
            LocalDateTime now = inv.getArgument(1);
            for (PasswordResetToken t : tokenStore) {
                if (h.equals(t.getResetTokenHash()) && t.isVerified() && !t.isUsed() && !t.isInvalidated()
                        && t.getResetTokenExpiresAt() != null && now.isBefore(t.getResetTokenExpiresAt())) {
                    t.setUsed(true);
                    t.setInvalidated(true);
                    return 1;
                }
            }
            return 0;
        });

        forgotPasswordService = new ForgotPasswordService(
                userRepository,
                tokenRepository,
                rateLimitRepository,
                emailService,
                passwordEncoder,
                mutableClock,
                "unit-test-separate-otp-hmac-secret-key",
                5,
                10,
                20,
                30
        );
    }

    @Test
    void registeredAndUnregisteredEmailsReturnIdenticalMessageAndOtpIsHashed() {
        when(userRepository.findByEmail("unknown@bss.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("app@bsssuraksha.com")).thenReturn(Optional.of(applicant));

        PasswordResetMessageResponse unreg = forgotPasswordService.requestPasswordResetOtp("unknown@bss.com", "10.0.0.1");
        PasswordResetMessageResponse reg = forgotPasswordService.requestPasswordResetOtp("app@bsssuraksha.com", "10.0.0.2");

        assertThat(unreg.getMessage()).isEqualTo(ForgotPasswordService.GENERIC_OTP_RESPONSE);
        assertThat(reg.getMessage()).isEqualTo(ForgotPasswordService.GENERIC_OTP_RESPONSE);

        // Email dispatched ONLY for registered user
        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(1)).sendPasswordResetOtpEmail(eq("app@bsssuraksha.com"), eq("Applicant User"), otpCaptor.capture());

        String sentOtp = otpCaptor.getValue();
        assertThat(sentOtp).matches("^\\d{6}$");
        assertThat(tokenStore).hasSize(1);
        // Stored OTP is keyed hash, NEVER plain text
        assertThat(tokenStore.get(0).getOtpHash()).isNotEqualTo(sentOtp).hasSize(64);
    }

    @Test
    void otpExpiresAfterFiveMinutesAndIsSingleUse() {
        when(userRepository.findByEmail("app@bsssuraksha.com")).thenReturn(Optional.of(applicant));
        forgotPasswordService.requestPasswordResetOtp("app@bsssuraksha.com", "10.0.0.3");

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetOtpEmail(eq("app@bsssuraksha.com"), any(), otpCaptor.capture());
        String otp = otpCaptor.getValue();

        // Advance clock by 5 minutes + 1 second -> OTP expired
        mutableClock.advanceSeconds(301);
        assertThatThrownBy(() -> forgotPasswordService.verifyOtp("app@bsssuraksha.com", otp, "10.0.0.3"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired");

        // Advance clock past window, request fresh OTP, verify once, second verify fails (single-use)
        mutableClock.advanceSeconds(1800);
        forgotPasswordService.requestPasswordResetOtp("app@bsssuraksha.com", "10.0.0.3");
        verify(emailService, times(2)).sendPasswordResetOtpEmail(eq("app@bsssuraksha.com"), any(), otpCaptor.capture());
        String freshOtp = otpCaptor.getValue();

        VerifyOtpResponse ok = forgotPasswordService.verifyOtp("app@bsssuraksha.com", freshOtp, "10.0.0.3");
        assertThat(ok.isVerified()).isTrue();
        assertThat(ok.getResetToken()).isNotBlank();

        assertThatThrownBy(() -> forgotPasswordService.verifyOtp("app@bsssuraksha.com", freshOtp, "10.0.0.3"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been used");
    }

    @Test
    void resendCooldownAndAbuseLimitNotResetAcrossResends() {
        when(userRepository.findByEmail("app@bsssuraksha.com")).thenReturn(Optional.of(applicant));
        forgotPasswordService.requestPasswordResetOtp("app@bsssuraksha.com", "10.0.0.4");

        // Immediate resend within 60 seconds rejected (429 TooManyRequestsException)
        assertThatThrownBy(() -> forgotPasswordService.resendOtp("app@bsssuraksha.com", "10.0.0.4"))
                .isInstanceOf(TooManyRequestsException.class)
                .hasMessageContaining("wait");

        // Consume 3 invalid OTP attempts on first OTP
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> forgotPasswordService.verifyOtp("app@bsssuraksha.com", "000000", "10.0.0.4"))
                    .isInstanceOf(BadRequestException.class);
        }

        // Resend after 65s succeeds -> previous OTP invalidated, BUT cumulative failed attempts preserved at 3
        mutableClock.advanceSeconds(65);
        forgotPasswordService.resendOtp("app@bsssuraksha.com", "10.0.0.4");
        assertThat(tokenStore.get(0).isInvalidated()).isTrue();

        // Only 2 failed attempts remain (4th fails with remaining count, 5th triggers lock!)
        assertThatThrownBy(() -> forgotPasswordService.verifyOtp("app@bsssuraksha.com", "111111", "10.0.0.4"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("1 attempt");

        assertThatThrownBy(() -> forgotPasswordService.verifyOtp("app@bsssuraksha.com", "111111", "10.0.0.4"))
                .isInstanceOf(TooManyRequestsException.class)
                .hasMessageContaining("Maximum verification attempts");

        // Further resends CANNOT bypass the failed-attempt abuse lock
        mutableClock.advanceSeconds(65);
        assertThatThrownBy(() -> forgotPasswordService.resendOtp("app@bsssuraksha.com", "10.0.0.4"))
                .isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void enforcesMin15CharsMax72Utf8BytesMismatchNonReuseAndTokenVersionIncrement() {
        when(userRepository.findByEmail("app@bsssuraksha.com")).thenReturn(Optional.of(applicant));
        forgotPasswordService.requestPasswordResetOtp("app@bsssuraksha.com", "10.0.0.5");

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetOtpEmail(eq("app@bsssuraksha.com"), any(), otpCaptor.capture());

        String resetToken = forgotPasswordService.verifyOtp("app@bsssuraksha.com", otpCaptor.getValue(), "10.0.0.5")
                .getResetToken();

        // Short (< 15 chars) rejected
        ResetPasswordRequest shortReq = new ResetPasswordRequest();
        shortReq.setResetToken(resetToken);
        shortReq.setNewPassword("ShortPass12!");
        shortReq.setConfirmPassword("ShortPass12!");
        assertThatThrownBy(() -> forgotPasswordService.resetPassword(shortReq, "10.0.0.5"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("15 characters");

        // Exceeds 72 UTF-8 bytes (e.g., 25 x 3-byte '₹' chars = 75 bytes) rejected without silent truncation!
        String over72Utf8 = "₹".repeat(25);
        ResetPasswordRequest overByteReq = new ResetPasswordRequest();
        overByteReq.setResetToken(resetToken);
        overByteReq.setNewPassword(over72Utf8);
        overByteReq.setConfirmPassword(over72Utf8);
        assertThatThrownBy(() -> forgotPasswordService.resetPassword(overByteReq, "10.0.0.5"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("72 UTF-8 bytes");

        // Mismatch rejected
        ResetPasswordRequest mismatchReq = new ResetPasswordRequest();
        mismatchReq.setResetToken(resetToken);
        mismatchReq.setNewPassword("MyNewSecurePassphrase15");
        mismatchReq.setConfirmPassword("DifferentPassphrase15!");
        assertThatThrownBy(() -> forgotPasswordService.resetPassword(mismatchReq, "10.0.0.5"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("match");

        // Reuse same old password rejected
        ResetPasswordRequest reuseReq = new ResetPasswordRequest();
        reuseReq.setResetToken(resetToken);
        reuseReq.setNewPassword("ExistingSecretPassphrase123");
        reuseReq.setConfirmPassword("ExistingSecretPassphrase123");
        assertThatThrownBy(() -> forgotPasswordService.resetPassword(reuseReq, "10.0.0.5"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("different from your current password");

        // Valid multi-word passphrase >= 15 chars & <= 72 bytes succeeds, increments tokenVersion, sends confirmation
        ResetPasswordRequest validReq = new ResetPasswordRequest();
        validReq.setResetToken(resetToken);
        validReq.setNewPassword("amber navy guard shield 2026");
        validReq.setConfirmPassword("amber navy guard shield 2026");

        PasswordResetMessageResponse resetRes = forgotPasswordService.resetPassword(validReq, "10.0.0.5");
        assertThat(resetRes.getMessage()).isEqualTo(ForgotPasswordService.GENERIC_PASSWORD_RESET_SUCCESS);
        assertThat(applicant.getTokenVersion()).isEqualTo(1);
        assertThat(applicant.getRole()).isEqualTo(Role.APPLICANT);
        assertThat(applicant.isEnabled()).isTrue();
        assertThat(passwordEncoder.matches("amber navy guard shield 2026", applicant.getPassword())).isTrue();
        verify(emailService).sendPasswordResetConfirmationEmail(eq("app@bsssuraksha.com"), eq("Applicant User"), any());
    }

    private static class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;

        MutableClock(Instant initial, ZoneId zone) {
            this.instant = initial;
            this.zone = zone;
        }

        void advanceSeconds(long seconds) {
            this.instant = this.instant.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(this.instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
