package com.bss.security.integration;

import com.bss.security.config.TimeConfig;
import com.bss.security.entity.*;
import com.bss.security.repository.AttendanceRepository;
import com.bss.security.repository.PayrollRepository;
import com.bss.security.repository.SecurityGuardRepository;
import com.bss.security.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("pgtest")
class PayrollIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SecurityGuardRepository guardRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private PayrollRepository payrollRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String loginAndGetToken(String email, String password, String expectedRole) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(expectedRole))
                .andReturn();
        String token = objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();

        // Ensure JWT payload itself contains ZERO salary information
        String[] parts = token.split("\\.");
        String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        assertThat(payloadJson).doesNotContainIgnoringCase("salary");
        return token;
    }

    @Test
    void completePostgreSqlPayrollAndOvertimeWorkflowMeetsAllCompanyAndSecurityRules() throws Exception {
        String adminToken = loginAndGetToken("admin.test@bsssuraksha.com", "AdminTest@123", "ADMIN");

        // Create supervisor & applicant for role boundary verification
        User sup = new User("Payroll Sup", "pay.sup@bss.com", "9800000001", passwordEncoder.encode("Sup@1234"), Role.SUPERVISOR);
        sup = userRepository.save(sup);
        String supToken = loginAndGetToken("pay.sup@bss.com", "Sup@1234", "SUPERVISOR");

        User appUser = new User("Payroll App", "pay.app@bss.com", "9800000002", passwordEncoder.encode("App@1234"), Role.APPLICANT);
        userRepository.save(appUser);
        String appToken = loginAndGetToken("pay.app@bss.com", "App@1234", "APPLICANT");

        LocalDate todayIst = LocalDate.now(TimeConfig.IST_ZONE);
        YearMonth prevMonth = YearMonth.from(todayIst).minusMonths(1);
        int year = prevMonth.getYear();
        int month = prevMonth.getMonthValue();

        // Guard 1: Example 1 -> Rs. 12000/mo, 21 PRESENT, 1 OT -> Working 8400, OT 400, Total 8800
        // (Remaining days of prevMonth marked ABSENT for clean complete attendance)
        SecurityGuard guard1 = new SecurityGuard(
                "BSS-P-101", "Vikram Singh", "9811111101", "Alpha Plant", sup, prevMonth.atDay(1), true);
        guard1 = guardRepository.save(guard1);

        // Guard 2: Example 2 -> Rs. 10000/mo, 23 PRESENT, 3 OT -> Payable Days 26, Total 8666.67 (no intermediate rounding!)
        SecurityGuard guard2 = new SecurityGuard(
                "BSS-P-102", "Manoj Tiwari", "9811111102", "Beta Tower", sup, prevMonth.atDay(1), true);
        guard2 = guardRepository.save(guard2);

        // Guard 3: Example 3 -> Rs. 15000/mo, joined prevMonth day 1, 28 PRESENT + 5 OT = 33 payable days -> 16500.00 (>30 payable days)
        // Plus Guard 4 joined mid-month (prevMonth day 15) with 10 PRESENT and 0 ABSENT and missing remaining days -> flagged incomplete!
        SecurityGuard guard3 = new SecurityGuard(
                "BSS-P-103", "Rakesh Sharma", "9811111103", "Gamma Hub", sup, prevMonth.atDay(1), true);
        guard3 = guardRepository.save(guard3);

        SecurityGuard guard4 = new SecurityGuard(
                "BSS-P-104", "Dinesh Verma", "9811111104", "Delta Gate", sup, prevMonth.atDay(15), true);
        guard4 = guardRepository.save(guard4);

        // 1. Admin sets different salaries for each guard (effective from start of prevMonth)
        List<Map<String, Object>> salaryConfigs = List.of(
                Map.<String, Object>of("guardId", guard1.getId(), "monthlySalary", 12000, "effectiveFrom", prevMonth.atDay(1).toString(), "notes", "Base"),
                Map.<String, Object>of("guardId", guard2.getId(), "monthlySalary", 10000, "effectiveFrom", prevMonth.atDay(1).toString(), "notes", "Base"),
                Map.<String, Object>of("guardId", guard3.getId(), "monthlySalary", 15000, "effectiveFrom", prevMonth.atDay(1).toString(), "notes", "Senior"),
                Map.<String, Object>of("guardId", guard4.getId(), "monthlySalary", 12000, "effectiveFrom", prevMonth.atDay(15).toString(), "notes", "Mid-month join")
        );
        for (Map<String, Object> body : salaryConfigs) {
            mockMvc.perform(post("/api/admin/salaries")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isCreated());
        }

        // 2. Seed historical month attendance for prevMonth in PostgreSQL
        seedAttendance(guard1, sup, prevMonth, 1, 21, 1, prevMonth.lengthOfMonth() - 21);
        seedAttendance(guard2, sup, prevMonth, 1, 23, 3, prevMonth.lengthOfMonth() - 23);
        seedAttendance(guard3, sup, prevMonth, 1, 28, 5, prevMonth.lengthOfMonth() - 28);
        // Guard 4 joined day 15: mark 10 present days (15..24), leave day 25..monthEnd unmarked (missing)!
        seedAttendance(guard4, sup, prevMonth, 15, 10, 0, 0);

        // 3. Supervisor live OT rules enforcement on todayIst (Guard 1):
        // Half OT (0.5) rejected -> 400
        mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", "Bearer " + supToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guard1.getId() + ",\"attendanceDate\":\"" + todayIst + "\",\"status\":\"PRESENT\",\"overtimeCount\":0.5}"))
                .andExpect(status().isBadRequest());

        // OT on ABSENT rejected -> 400
        mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", "Bearer " + supToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guard1.getId() + ",\"attendanceDate\":\"" + todayIst + "\",\"status\":\"ABSENT\",\"overtime\":true}"))
                .andExpect(status().isBadRequest());

        // Valid PRESENT + Full OT (1) created -> 201
        MvcResult liveAttRes = mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", "Bearer " + supToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guard1.getId() + ",\"attendanceDate\":\"" + todayIst + "\",\"status\":\"PRESENT\",\"overtime\":true,\"remarks\":\"Live OT\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overtimeCount").value(1))
                .andReturn();
        long liveAttId = objectMapper.readTree(liveAttRes.getResponse().getContentAsString()).get("id").asLong();

        // Same-day OT edit succeeds -> update to PRESENT OT=0
        mockMvc.perform(put("/api/supervisor/attendance/" + liveAttId)
                        .header("Authorization", "Bearer " + supToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"attendanceDate\":\"" + todayIst + "\",\"status\":\"PRESENT\",\"overtimeCount\":0,\"remarks\":\"Updated OT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overtimeCount").value(0));

        // Duplicate same-day submission rejected -> 409 Conflict
        mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", "Bearer " + supToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guard1.getId() + ",\"attendanceDate\":\"" + todayIst + "\",\"status\":\"PRESENT\",\"overtimeCount\":1}"))
                .andExpect(status().isConflict());

        // Yesterday OT/attendance edit locked -> 400 Bad Request
        final long guard1Id = guard1.getId();
        Attendance yesterdayAtt = attendanceRepository.findAll().stream()
                .filter(a -> a.getGuard().getId().equals(guard1Id) && a.getAttendanceDate().equals(prevMonth.atDay(1)))
                .findFirst().orElseThrow();
        mockMvc.perform(put("/api/supervisor/attendance/" + yesterdayAtt.getId())
                        .header("Authorization", "Bearer " + supToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"attendanceDate\":\"" + prevMonth.atDay(1) + "\",\"status\":\"PRESENT\",\"overtimeCount\":1}"))
                .andExpect(status().isBadRequest());

        // 4. Generate monthly payroll for prevMonth
        mockMvc.perform(post("/api/admin/payroll/generate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":" + year + ",\"month\":" + month + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdCount").value(4));

        // Duplicate payroll creation rejected -> 409 Conflict
        mockMvc.perform(post("/api/admin/payroll")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guard1.getId() + ",\"year\":" + year + ",\"month\":" + month + "}"))
                .andExpect(status().isConflict());

        // Fetch monthly dashboard and assert exact numbers across all 4 guards
        MvcResult listRes = mockMvc.perform(get("/api/admin/payroll?year=" + year + "&month=" + month)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.policyConfigured").value(false))
                .andReturn();
        JsonNode root = objectMapper.readTree(listRes.getResponse().getContentAsString());

        Map<Long, JsonNode> byGuardId = new HashMap<>();
        for (JsonNode p : root.get("payrolls")) {
            byGuardId.put(p.get("guardId").asLong(), p);
        }

        // Example 1 check
        JsonNode p1 = byGuardId.get(guard1.getId());
        assertThat(new BigDecimal(p1.get("workingSalary").asText())).isEqualByComparingTo("8400.00");
        assertThat(new BigDecimal(p1.get("otAmount").asText())).isEqualByComparingTo("400.00");
        assertThat(new BigDecimal(p1.get("totalEarnedSalary").asText())).isEqualByComparingTo("8800.00");

        // Example 2 check
        JsonNode p2 = byGuardId.get(guard2.getId());
        assertThat(new BigDecimal(p2.get("totalEarnedSalary").asText())).isEqualByComparingTo("8666.67");

        // Example 3 check (>30 payable days)
        JsonNode p3 = byGuardId.get(guard3.getId());
        assertThat(new BigDecimal(p3.get("totalPayableDays").asText())).isEqualByComparingTo("33.00");
        assertThat(new BigDecimal(p3.get("totalEarnedSalary").asText())).isEqualByComparingTo("16500.00");

        // Guard 4 mid-month joining & incomplete attendance check
        JsonNode p4 = byGuardId.get(guard4.getId());
        assertThat(p4.get("absentDays").asInt()).isEqualTo(0); // missing NOT counted as absent
        assertThat(p4.get("incompleteAttendance").asBoolean()).isTrue();
        assertThat(p4.get("missingAttendanceDays").asInt()).isEqualTo(prevMonth.lengthOfMonth() - 24);
        assertThat(new BigDecimal(p4.get("totalEarnedSalary").asText())).isEqualByComparingTo("4000.00");

        long payroll1Id = p1.get("id").asLong();

        // 5. Approval blocked before policy configured -> 400
        mockMvc.perform(patch("/api/admin/payroll/" + payroll1Id + "/approve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // Configure policy -> 200
        mockMvc.perform(put("/api/admin/payroll/policy")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "policyName": "BSS Confirmed Policy",
                                  "salaryDivisor": 30,
                                  "leavePayFactor": 0.00,
                                  "halfDayPayFactor": 0.50,
                                  "paidHolidayPayFactor": 1.00,
                                  "defaultPaidHolidays": 0,
                                  "overtimeDayMultiplier": 1.00,
                                  "statutoryOtRuleNote": "Confirmed"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configured").value(true));

        // Approve & Mark Paid Guard 1
        mockMvc.perform(patch("/api/admin/payroll/" + payroll1Id + "/approve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewNotes\":\"Verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(patch("/api/admin/payroll/" + payroll1Id + "/mark-paid")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentDate\":\"" + todayIst + "\",\"paymentMethod\":\"NEFT\",\"paymentReferenceNumber\":\"UTR-888999\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paymentReferenceNumber").value("UTR-888999"));

        // Historical salary revision effective NEXT month preserves prevMonth PAID payroll & creates salary history
        LocalDate nextMonthStart = todayIst.withDayOfMonth(1);
        mockMvc.perform(post("/api/admin/salaries")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":" + guard1.getId() + ",\"monthlySalary\":18000,\"effectiveFrom\":\"" + nextMonthStart + "\",\"notes\":\"Increment\"}"))
                .andExpect(status().isCreated());

        // History shows 2 versions, old one closed with effectiveTo
        mockMvc.perform(get("/api/admin/salaries/guard/" + guard1.getId() + "/history")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].monthlySalary").value(18000))
                .andExpect(jsonPath("$[1].monthlySalary").value(12000))
                .andExpect(jsonPath("$[1].effectiveTo").value(nextMonthStart.minusDays(1).toString()));

        // Prev month PAID payroll stays Rs. 8800.00!
        Payroll historical = payrollRepository.findByIdWithDetails(payroll1Id).orElseThrow();
        assertThat(historical.getMonthlySalary()).isEqualByComparingTo("12000.00");
        assertThat(historical.getTotalEarnedSalary()).isEqualByComparingTo("8800.00");

        // 6. Download PDF salary slip & verify valid PDF with logo + employee/payment details
        MvcResult pdfRes = mockMvc.perform(get("/api/admin/payroll/" + payroll1Id + "/slip")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        String pdfText = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        assertThat(pdfText).startsWith("%PDF-1.4");
        assertThat(pdfText).contains("/ImLogo", "BSS SURAKSHA SERVICES PVT. LTD.", "BSS-P-101", "Vikram Singh", "8,800.00", "PAID", "Authorized Signatory");

        // 7. Export Excel (.xlsx) and CSV
        MvcResult xlsxRes = mockMvc.perform(get("/api/admin/payroll/export?format=xlsx&year=" + year + "&month=" + month)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        List<String> zipNames = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(xlsxRes.getResponse().getContentAsByteArray()))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                zipNames.add(entry.getName());
            }
        }
        assertThat(zipNames).contains("[Content_Types].xml", "xl/workbook.xml", "xl/worksheets/sheet1.xml");

        mockMvc.perform(get("/api/admin/payroll/export?format=csv&year=" + year + "&month=" + month)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vikram Singh")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("8800.00")));

        // 8. Confidentiality: Supervisor & Applicant blocked from ALL payroll & salary endpoints
        for (String unauthorizedToken : List.of(supToken, appToken)) {
            mockMvc.perform(get("/api/admin/payroll").header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/salaries").header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/payroll/" + payroll1Id + "/slip").header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/payroll/export").header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());
        }

        // Supervisor dashboard / attendance responses contain ZERO salary or payment strings
        String supDashJson = mockMvc.perform(get("/api/supervisor/dashboard")
                        .header("Authorization", "Bearer " + supToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(supDashJson).doesNotContain("monthlySalary", "perDaySalary", "otAmount", "totalEarnedSalary", "workingSalary");
    }

    private void seedAttendance(SecurityGuard guard, User supervisor, YearMonth ym,
                                int startDay, int presentCount, int otCount, int absentCount) {
        int day = startDay;
        List<Attendance> batch = new ArrayList<>();
        for (int i = 0; i < presentCount; i++) {
            int ot = i < otCount ? 1 : 0;
            batch.add(new Attendance(guard, supervisor, ym.atDay(day++), AttendanceStatus.PRESENT, ot, "Shift"));
        }
        for (int i = 0; i < absentCount; i++) {
            batch.add(new Attendance(guard, supervisor, ym.atDay(day++), AttendanceStatus.ABSENT, 0, "Absent"));
        }
        attendanceRepository.saveAllAndFlush(batch);
    }
}
