package com.bss.security.integration;

import com.bss.security.entity.PasswordResetToken;
import com.bss.security.entity.Role;
import com.bss.security.entity.User;
import com.bss.security.repository.PasswordResetTokenRepository;
import com.bss.security.repository.UserRepository;
import com.bss.security.service.ForgotPasswordService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("pgtest")
class PasswordResetIntegrationTest {

    private static GreenMail greenMail;

    @BeforeAll
    static void startTestSmtpServer() {
        greenMail = new GreenMail(ServerSetupTest.SMTP.dynamicPort());
        greenMail.start();
    }

    @AfterAll
    static void stopTestSmtpServer() {
        if (greenMail != null) {
            greenMail.stop();
        }
    }

    @DynamicPropertySource
    static void registerMailProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", () -> "127.0.0.1");
        registry.add("spring.mail.port", () -> greenMail.getSmtp().getPort());
        registry.add("spring.mail.username", () -> "");
        registry.add("spring.mail.password", () -> "");
        registry.add("spring.mail.properties.mail.smtp.auth", () -> "false");
        registry.add("spring.mail.properties.mail.smtp.starttls.enable", () -> "false");
        registry.add("spring.mail.properties.mail.smtp.starttls.required", () -> "false");
        registry.add("app.mail.from", () -> "no-reply@bsssuraksha.com");
        registry.add("app.otp.secret", () -> "pgtest-otp-hmac-secret-key-2026");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearMailbox() throws Exception {
        greenMail.purgeEmailFromAllMailboxes();
    }

    @Test
    void endToEndPasswordResetSupportsAllRolesInvalidatesOldJwtsAndEnforcesSecurityRules() throws Exception {
        // 1. Seed isolated Admin, Supervisor, and Applicant accounts (preserves shared DataInitializer admin)
        User admin = userRepository.findByEmail("otp.admin@bss.com").orElseGet(() ->
                userRepository.save(new User(
                        "OTP Admin",
                        "otp.admin@bss.com",
                        "9811100010",
                        passwordEncoder.encode("InitialAdminPass15!"),
                        Role.ADMIN
                )));
        User supervisor = userRepository.findByEmail("otp.sup@bss.com").orElseGet(() ->
                userRepository.save(new User(
                        "OTP Supervisor",
                        "otp.sup@bss.com",
                        "9811100011",
                        passwordEncoder.encode("InitialSupPass15!"),
                        Role.SUPERVISOR
                )));
        User applicant = userRepository.findByEmail("otp.app@bss.com").orElseGet(() ->
                userRepository.save(new User(
                        "OTP Applicant",
                        "otp.app@bss.com",
                        "9811100012",
                        passwordEncoder.encode("InitialAppPass15!"),
                        Role.APPLICANT
                )));

        // Unregistered email returns exact same generic response and dispatches ZERO emails
        mockMvc.perform(post("/api/auth/forgot-password")
                        .header("X-Forwarded-For", "192.168.10.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody.here@bss.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ForgotPasswordService.GENERIC_OTP_RESPONSE));
        assertThat(greenMail.getReceivedMessages()).isEmpty();

        // 2. Test full password reset across ADMIN, SUPERVISOR, and APPLICANT
        verifyFullRolePasswordReset(
                admin.getEmail(),
                "InitialAdminPass15!",
                "bss admin new passphrase 2026",
                "ADMIN",
                "192.168.10.2"
        );
        verifyFullRolePasswordReset(
                supervisor.getEmail(),
                "InitialSupPass15!",
                "supervisor guard shield key 2026",
                "SUPERVISOR",
                "192.168.10.3"
        );
        verifyFullRolePasswordReset(
                applicant.getEmail(),
                "InitialAppPass15!",
                "applicant career portal secret 2026",
                "APPLICANT",
                "192.168.10.4"
        );

        // 3. Test Resend cooldown (60s), Invalid OTP, Single-use OTP, & Concurrent Reset Token Race Prevention
        String raceEmail = "otp.race@bss.com";
        userRepository.save(new User(
                "Race Tester",
                raceEmail,
                "9811100099",
                passwordEncoder.encode("InitialRaceSecret15!"),
                Role.APPLICANT
        ));
        greenMail.purgeEmailFromAllMailboxes();

        mockMvc.perform(post("/api/auth/forgot-password")
                        .header("X-Forwarded-For", "192.168.10.20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + raceEmail + "\"}"))
                .andExpect(status().isOk());

        // Resend immediately -> 429 Cooldown
        mockMvc.perform(post("/api/auth/resend-otp")
                        .header("X-Forwarded-For", "192.168.10.20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + raceEmail + "\"}"))
                .andExpect(status().isTooManyRequests());

        MimeMessage[] msgs = greenMail.getReceivedMessages();
        assertThat(msgs).hasSize(1);
        String otp = extractOtpFromMessage(msgs[0]);

        // Verify OTP hash is stored in PostgreSQL rather than plain OTP
        User raceUser = userRepository.findByEmail(raceEmail).orElseThrow();
        PasswordResetToken stored = tokenRepository.findTopByUserIdOrderByCreatedAtDescIdDesc(raceUser.getId()).orElseThrow();
        assertThat(stored.getOtpHash()).isNotEqualTo(otp).doesNotContain(otp);

        // Wrong OTP -> 400
        mockMvc.perform(post("/api/auth/verify-otp")
                        .header("X-Forwarded-For", "192.168.10.20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + raceEmail + "\",\"otp\":\"999999\"}"))
                .andExpect(status().isBadRequest());

        // Valid OTP -> returns cryptographic single-use reset token
        MvcResult verifyRes = mockMvc.perform(post("/api/auth/verify-otp")
                        .header("X-Forwarded-For", "192.168.10.20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + raceEmail + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String resetToken = objectMapper.readTree(verifyRes.getResponse().getContentAsString()).get("resetToken").asText();

        // Single-use OTP: second verify fails -> 400
        mockMvc.perform(post("/api/auth/verify-otp")
                        .header("X-Forwarded-For", "192.168.10.20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + raceEmail + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isBadRequest());

        // Using a normal JWT as resetToken fails -> 400
        String loginJwt = login(raceEmail, "InitialRaceSecret15!", "APPLICANT");
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "resetToken", loginJwt,
                                "newPassword", "attempted jwt bypass passphrase",
                                "confirmPassword", "attempted jwt bypass passphrase"
                        ))))
                .andExpect(status().isBadRequest());

        // Concurrent Reset Token Reuse Race: two simultaneous resets with same token -> strictly ONE 200 and ONE 400
        String concurrentBody = objectMapper.writeValueAsString(Map.of(
                "resetToken", resetToken,
                "newPassword", "concurrent safe passphrase 2026!",
                "confirmPassword", "concurrent safe passphrase 2026!"
        ));
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        Callable<Integer> resetCall = () -> {
            startGate.await(5, TimeUnit.SECONDS);
            return mockMvc.perform(post("/api/auth/reset-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(concurrentBody))
                    .andReturn().getResponse().getStatus();
        };
        Future<Integer> f1 = executor.submit(resetCall);
        Future<Integer> f2 = executor.submit(resetCall);
        startGate.countDown();
        List<Integer> statuses = List.of(f1.get(15, TimeUnit.SECONDS), f2.get(15, TimeUnit.SECONDS));
        executor.shutdownNow();
        assertThat(statuses).containsExactlyInAnyOrder(200, 400);

        // 4. Per-account & Per-IP rate limiting -> 429 after 5 account requests from distinct IPs
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/auth/forgot-password")
                            .header("X-Forwarded-For", "192.168.99." + i)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"ratelimit.target@bss.com\"}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/auth/forgot-password")
                        .header("X-Forwarded-For", "192.168.99.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ratelimit.target@bss.com\"}"))
                .andExpect(status().isTooManyRequests());

        // Per-IP rate limiting across distinct target emails -> 429 after 15 requests from one IP
        for (int i = 1; i <= 15; i++) {
            mockMvc.perform(post("/api/auth/forgot-password")
                            .header("X-Forwarded-For", "192.168.200.5")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"probe" + i + "@bss.com\"}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/auth/forgot-password")
                        .header("X-Forwarded-For", "192.168.200.5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"probe16@bss.com\"}"))
                .andExpect(status().isTooManyRequests());
    }

    private void verifyFullRolePasswordReset(
            String email, String oldPassword, String newPassword, String expectedRole, String clientIp) throws Exception {
        greenMail.purgeEmailFromAllMailboxes();

        // Issue pre-reset login JWT
        String oldJwt = login(email, oldPassword, expectedRole);
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + oldJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(expectedRole));

        // Request OTP
        mockMvc.perform(post("/api/auth/forgot-password")
                        .header("X-Forwarded-For", clientIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ForgotPasswordService.GENERIC_OTP_RESPONSE));

        MimeMessage[] received = greenMail.getReceivedMessages();
        assertThat(received).hasSize(1);
        assertThat(received[0].getSubject()).isEqualTo("BSS Security Services - Password Reset OTP");
        String bodyHtml = extractText(received[0]);
        assertThat(bodyHtml)
                .contains("We received a request to reset your BSS account password.")
                .contains("This code is valid for 5 minutes.")
                .contains("BSS Suraksha Services Pvt. Ltd.");
        String otp = extractOtpFromMessage(received[0]);

        // Verify OTP
        MvcResult verifyRes = mockMvc.perform(post("/api/auth/verify-otp")
                        .header("X-Forwarded-For", clientIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andReturn();
        String resetToken = objectMapper.readTree(verifyRes.getResponse().getContentAsString()).get("resetToken").asText();

        // Reset Password
        mockMvc.perform(post("/api/auth/reset-password")
                        .header("X-Forwarded-For", clientIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "resetToken", resetToken,
                                "newPassword", newPassword,
                                "confirmPassword", newPassword
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ForgotPasswordService.GENERIC_PASSWORD_RESET_SUCCESS));

        // Confirmation email sent too
        MimeMessage[] afterReset = greenMail.getReceivedMessages();
        assertThat(afterReset).hasSize(2);
        assertThat(afterReset[1].getSubject()).isEqualTo("BSS Security Services - Password Reset Confirmation");

        // Old JWT is immediately invalidated!
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + oldJwt))
                .andExpect(status().isUnauthorized());

        // Old password rejected!
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", oldPassword))))
                .andExpect(status().isUnauthorized());

        // New password succeeds & preserves role!
        String newJwt = login(email, newPassword, expectedRole);
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + newJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(expectedRole));
    }

    private String login(String email, String password, String expectedRole) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(expectedRole))
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private String extractOtpFromMessage(MimeMessage message) throws Exception {
        String text = extractText(message);
        Matcher matcher = Pattern.compile("(?<!\\d)(\\d{6})(?!\\d)").matcher(text.replaceAll("<[^>]+>", " "));
        assertThat(matcher.find()).as("Expected 6-digit OTP in email body").isTrue();
        return matcher.group(1);
    }

    private String extractText(Part part) throws Exception {
        if (part.isMimeType("text/*")) {
            return String.valueOf(part.getContent());
        }
        if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mp.getCount(); i++) {
                BodyPart bp = mp.getBodyPart(i);
                sb.append(extractText(bp)).append('\n');
            }
            return sb.toString();
        }
        return "";
    }
}
