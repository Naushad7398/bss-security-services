package com.bss.security.integration;

import com.bss.security.config.TimeConfig;
import com.bss.security.entity.Job;
import com.bss.security.entity.JobStatus;
import com.bss.security.repository.DocumentAccessAuditRepository;
import com.bss.security.repository.JobRepository;
import com.bss.security.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("pgtest")
class PostgreSqlMigrationAndWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DocumentAccessAuditRepository auditRepository;

    private byte[] createPngBytes() throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 10, 10);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private byte[] createPdfBytes() {
        return "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF".getBytes(StandardCharsets.UTF_8);
    }

    private String loginAndGetToken(String email, String password, String expectedRole) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(expectedRole))
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void fullEndToEndPostgreSqlWorkflowSucceeds() throws Exception {
        String adminToken = loginAndGetToken("admin.test@bsssuraksha.com", "AdminTest@123", "ADMIN");

        // Publish a job via JobRepository for test isolation
        Job job = new Job(
                "Industrial Security Guard " + System.currentTimeMillis(),
                "Industrial Security",
                "Gorakhpur",
                "Full Time",
                "0-2 Years",
                "16000-20000",
                "Guarding duties",
                JobStatus.PUBLISHED
        );
        job.setResponsibilities("Patrolling");
        job.setRequirements("10th Pass");
        job.setSkills("Discipline");
        job.setDeadline(LocalDate.now().plusDays(30));
        job = jobRepository.save(job);

        // 1. Applicant registration & login (two applicants)
        String suffix = String.valueOf(System.currentTimeMillis());
        String app1Email = "applicant1." + suffix + "@test.com";
        String app2Email = "applicant2." + suffix + "@test.com";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ramesh Kumar\",\"email\":\"" + app1Email + "\",\"phone\":\"9876543210\",\"password\":\"Pass@123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("APPLICANT"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Suresh Verma\",\"email\":\"" + app2Email + "\",\"phone\":\"9876543299\",\"password\":\"Pass@123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("APPLICANT"));

        String app1Token = loginAndGetToken(app1Email, "Pass@123", "APPLICANT");
        String app2Token = loginAndGetToken(app2Email, "Pass@123", "APPLICANT");

        // 2. Admin creates Supervisor
        String supEmail = "supervisor." + suffix + "@bss.com";
        MvcResult supRes = mockMvc.perform(post("/api/admin/supervisors")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Vikram Supervisor\",\"email\":\"" + supEmail + "\",\"phone\":\"9811122233\",\"password\":\"SupPass@123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("SUPERVISOR"))
                .andReturn();
        long supervisorId = objectMapper.readTree(supRes.getResponse().getContentAsString()).get("id").asLong();
        String supervisorToken = loginAndGetToken(supEmail, "SupPass@123", "SUPERVISOR");

        // 3. Applicant 1 submits Stage 1 application with photo (no resume/education/aadhaar required)
        byte[] pngBytes = createPngBytes();
        MockMultipartFile photoPart = new MockMultipartFile("photo", "ramesh.png", "image/png", pngBytes);

        MvcResult applyRes = mockMvc.perform(multipart("/api/jobs/" + job.getId() + "/apply")
                        .file(photoPart)
                        .param("fullName", "Ramesh Kumar")
                        .param("address", "499D Surajkund Colony, Gorakhpur")
                        .param("phone", "9876543210")
                        .param("heightFeet", "5")
                        .param("heightInches", "9")
                        .param("declarationAccepted", "true")
                        .param("futureRecruitmentConsent", "false")
                        .header("Authorization", "Bearer " + app1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.documentVerificationStatus").value("NOT_SUBMITTED"))
                .andExpect(jsonPath("$.heightFormatted").value("5 ft 9 in"))
                .andExpect(jsonPath("$.hasPhoto").value(true))
                .andReturn();

        long app1Id = objectMapper.readTree(applyRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate application prevented (409 Conflict)
        mockMvc.perform(multipart("/api/jobs/" + job.getId() + "/apply")
                        .file(new MockMultipartFile("photo", "dup.png", "image/png", pngBytes))
                        .param("fullName", "Ramesh Kumar")
                        .param("address", "Gorakhpur")
                        .param("phone", "9876543210")
                        .param("heightFeet", "5")
                        .param("heightInches", "9")
                        .param("declarationAccepted", "true")
                        .header("Authorization", "Bearer " + app1Token))
                .andExpect(status().isConflict());

        // Document upload blocked while application is PENDING
        mockMvc.perform(multipart("/api/applications/my/" + app1Id + "/documents")
                        .file(new MockMultipartFile("identityDocument", "aadhaar.pdf", "application/pdf", createPdfBytes()))
                        .file(new MockMultipartFile("tenthMarksheet", "10th.pdf", "application/pdf", createPdfBytes()))
                        .param("identityMethod", "MASKED_AADHAAR")
                        .param("documentDeclarationAccepted", "true")
                        .header("Authorization", "Bearer " + app1Token))
                .andExpect(status().isBadRequest());

        // 4. Admin approves Application 1
        mockMvc.perform(patch("/api/admin/applications/" + app1Id + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Ownership & RBAC check: Applicant 2 & Supervisor cannot access Applicant 1's documents or photo
        mockMvc.perform(get("/api/applications/my/" + app1Id + "/documents")
                        .header("Authorization", "Bearer " + app2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/applications/" + app1Id + "/photo")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/documents/applications")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isForbidden());

        // 5. Applicant 1 uploads Masked Aadhaar + 10th Marksheet
        MvcResult uploadRes = mockMvc.perform(multipart("/api/applications/my/" + app1Id + "/documents")
                        .file(new MockMultipartFile("identityDocument", "masked_aadhaar.pdf", "application/pdf", createPdfBytes()))
                        .file(new MockMultipartFile("tenthMarksheet", "marksheet.png", "image/png", pngBytes))
                        .param("identityMethod", "MASKED_AADHAAR")
                        .param("documentDeclarationAccepted", "true")
                        .header("Authorization", "Bearer " + app1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentVerificationStatus").value("SUBMITTED"))
                .andReturn();

        JsonNode docsArray = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get("documents");
        assertThat(docsArray.size()).isEqualTo(2);
        long identityDocId = docsArray.get(0).get("id").asLong();

        // Employee creation blocked before document verification
        mockMvc.perform(post("/api/admin/guards/onboard/" + app1Id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joiningDate\":\"" + LocalDate.now(TimeConfig.IST_ZONE) + "\",\"designation\":\"Security Guard\",\"deploymentSite\":\"Site A\",\"supervisorId\":" + supervisorId + "}"))
                .andExpect(status().isBadRequest());

        // 6. Admin requests re-upload with reason
        mockMvc.perform(patch("/api/admin/documents/applications/" + app1Id + "/request-reupload")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Please upload clearer masked Aadhaar\",\"documentType\":\"IDENTITY_DOCUMENT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentVerificationStatus").value("REUPLOAD_REQUIRED"))
                .andExpect(jsonPath("$.documentReuploadReason").value("Please upload clearer masked Aadhaar"));

        // Applicant re-uploads Identity Document using Alternative ID
        mockMvc.perform(multipart("/api/applications/my/" + app1Id + "/documents")
                        .file(new MockMultipartFile("identityDocument", "pan.png", "image/png", pngBytes))
                        .param("identityMethod", "ALTERNATIVE_ID")
                        .param("alternativeDocumentLabel", "PAN Card")
                        .param("documentDeclarationAccepted", "true")
                        .header("Authorization", "Bearer " + app1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentVerificationStatus").value("SUBMITTED"));

        // 7. Admin views decrypted document and verifies documents
        mockMvc.perform(get("/api/admin/documents/" + identityDocId + "/content")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/documents/applications/" + app1Id + "/verify")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentVerificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.documentsVerifiedByAdminName").value("Test Super Admin"));

        // Applicant cannot modify verified documents
        mockMvc.perform(multipart("/api/applications/my/" + app1Id + "/documents")
                        .file(new MockMultipartFile("tenthMarksheet", "new.pdf", "application/pdf", createPdfBytes()))
                        .param("documentDeclarationAccepted", "true")
                        .header("Authorization", "Bearer " + app1Token))
                .andExpect(status().isBadRequest());

        // 8. Admin creates Employee from verified application (no login account created)
        long userCountBeforeOnboarding = userRepository.count();
        LocalDate istToday = LocalDate.now(TimeConfig.IST_ZONE);

        MvcResult onboardRes = mockMvc.perform(post("/api/admin/guards/onboard/" + app1Id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joiningDate\":\"" + istToday + "\",\"designation\":\"Industrial Security Guard\",\"deploymentSite\":\"Gorakhpur Tech Park\",\"supervisorId\":" + supervisorId + ",\"active\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Ramesh Kumar"))
                .andExpect(jsonPath("$.supervisorId").value(supervisorId))
                .andExpect(jsonPath("$.sourceApplicationId").value(app1Id))
                .andReturn();

        long guardId = objectMapper.readTree(onboardRes.getResponse().getContentAsString()).get("id").asLong();
        assertThat(userRepository.count()).isEqualTo(userCountBeforeOnboarding);

        // Duplicate employee creation from same application prevented (409 Conflict)
        mockMvc.perform(post("/api/admin/guards/onboard/" + app1Id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joiningDate\":\"" + istToday + "\",\"designation\":\"Security Guard\",\"deploymentSite\":\"Site A\",\"supervisorId\":" + supervisorId + "}"))
                .andExpect(status().isConflict());

        // 9. Supervisor sees assigned guard (without sensitive docs) and marks & updates today's attendance
        mockMvc.perform(get("/api/supervisor/guards")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(guardId))
                .andExpect(jsonPath("$[0].photoUrl").doesNotExist());

        MvcResult markAttRes = mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guardId + ",\"attendanceDate\":\"" + istToday + "\",\"status\":\"PRESENT\",\"remarks\":\"Reported on time\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PRESENT"))
                .andReturn();
        long attendanceId = objectMapper.readTree(markAttRes.getResponse().getContentAsString()).get("id").asLong();

        // Same-day update succeeds
        mockMvc.perform(put("/api/supervisor/attendance/" + attendanceId)
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"attendanceDate\":\"" + istToday + "\",\"status\":\"HALF_DAY\",\"remarks\":\"Half shift\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HALF_DAY"));

        // Duplicate attendance rejected (409) & past date rejected (400)
        mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guardId + ",\"attendanceDate\":\"" + istToday + "\",\"status\":\"PRESENT\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guardId + ",\"attendanceDate\":\"" + istToday.minusDays(1) + "\",\"status\":\"PRESENT\"}"))
                .andExpect(status().isBadRequest());

        // 10. Rejection + Future Contact Candidates + Consent Withdrawal + Photo Purge
        MvcResult apply2Res = mockMvc.perform(multipart("/api/jobs/" + job.getId() + "/apply")
                        .file(new MockMultipartFile("photo", "suresh.png", "image/png", pngBytes))
                        .param("fullName", "Suresh Verma")
                        .param("address", "Civil Lines, Gorakhpur")
                        .param("phone", "9876543299")
                        .param("heightFeet", "5")
                        .param("heightInches", "7")
                        .param("declarationAccepted", "true")
                        .param("futureRecruitmentConsent", "true")
                        .header("Authorization", "Bearer " + app2Token))
                .andExpect(status().isCreated())
                .andReturn();
        long app2Id = objectMapper.readTree(apply2Res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/admin/applications/" + app2Id + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rejectionReason\":\"Height below current shift requirement\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/admin/applications/future-candidates")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.applicationId == " + app2Id + ")].candidateName").value("Suresh Verma"));

        // Withdraw consent -> removes from future contact pool and purges candidate photo
        mockMvc.perform(patch("/api/applications/my/" + app2Id + "/withdraw-consent")
                        .header("Authorization", "Bearer " + app2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentWithdrawn").value(true))
                .andExpect(jsonPath("$.hasPhoto").value(false));

        // 11. Contact endpoint preserved
        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Client Corp\",\"email\":\"client@corp.com\",\"phone\":\"9664154689\",\"service\":\"Manned Guarding\",\"message\":\"Need 10 guards\"}"))
                .andExpect(status().isCreated());

        // Document audit logs recorded in PostgreSQL
        assertThat(auditRepository.findByApplicationIdOrderByAccessedAtDesc(app1Id)).isNotEmpty();
    }
}
