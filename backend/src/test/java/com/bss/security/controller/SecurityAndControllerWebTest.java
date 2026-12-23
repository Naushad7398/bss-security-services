package com.bss.security.controller;

import com.bss.security.config.SecurityConfig;
import com.bss.security.dto.response.*;
import com.bss.security.entity.AttendanceStatus;
import com.bss.security.entity.Role;
import com.bss.security.entity.User;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.exception.GlobalExceptionHandler;
import com.bss.security.security.*;
import com.bss.security.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        AuthController.class,
        PasswordResetController.class,
        AdminSupervisorController.class,
        AdminGuardController.class,
        AdminAttendanceController.class,
        AdminSalaryController.class,
        AdminPayrollController.class,
        SupervisorController.class
})
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class SecurityAndControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private ForgotPasswordService forgotPasswordService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private SupervisorService supervisorService;

    @MockitoBean
    private SecurityGuardService guardService;

    @MockitoBean
    private AttendanceService attendanceService;

    @MockitoBean
    private EmployeeSalaryService salaryService;

    @MockitoBean
    private PayrollService payrollService;

    @MockitoBean
    private SalarySlipPdfService salarySlipPdfService;

    @MockitoBean
    private PayrollExportService payrollExportService;

    private String bearerFor(User user) {
        when(customUserDetailsService.loadUserById(user.getId()))
                .thenReturn(UserPrincipal.create(user));
        return "Bearer " + jwtTokenProvider.generateTokenFromUser(user);
    }

    private User makeUser(Long id, Role role) {
        User u = new User(role.name() + " User", role.name().toLowerCase() + "@bss.com", "9876543210", "hash", role);
        u.setId(id);
        return u;
    }

    @Test
    void unauthenticatedRequestsAreRejectedWith401() throws Exception {
        mockMvc.perform(get("/api/supervisor/dashboard"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/supervisors"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleBasedAuthorizationEnforcesAdminAndSupervisorBoundaries() throws Exception {
        String adminJwt = bearerFor(makeUser(1L, Role.ADMIN));
        String supervisorJwt = bearerFor(makeUser(2L, Role.SUPERVISOR));
        String applicantJwt = bearerFor(makeUser(3L, Role.APPLICANT));

        when(supervisorService.getAllSupervisors(null, null)).thenReturn(List.of(new SupervisorResponse()));
        when(attendanceService.getSupervisorDashboard(2L)).thenReturn(new SupervisorDashboardResponse());

        // Admin can access admin endpoints, NOT supervisor attendance endpoints
        mockMvc.perform(get("/api/admin/supervisors").header("Authorization", adminJwt))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/supervisor/dashboard").header("Authorization", adminJwt))
                .andExpect(status().isForbidden());

        // Supervisor can access supervisor endpoints, NOT admin endpoints
        mockMvc.perform(get("/api/supervisor/dashboard").header("Authorization", supervisorJwt))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/supervisors").header("Authorization", supervisorJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/supervisors")
                        .header("Authorization", supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test\",\"email\":\"t@b.com\",\"phone\":\"9876543210\",\"password\":\"pass123\"}"))
                .andExpect(status().isForbidden());

        // Applicant cannot access either admin or supervisor endpoints
        mockMvc.perform(get("/api/supervisor/dashboard").header("Authorization", applicantJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/guards").header("Authorization", applicantJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/supervisors")
                        .header("Authorization", applicantJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test\",\"email\":\"t@b.com\",\"phone\":\"9876543210\",\"password\":\"pass123\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void commonLoginAndAdminOnlySupervisorCreationEnforceRoles() throws Exception {
        String adminJwt = bearerFor(makeUser(1L, Role.ADMIN));

        SupervisorResponse createdSup = new SupervisorResponse();
        createdSup.setId(55L);
        createdSup.setFullName("Field Supervisor");
        createdSup.setEmail("sup@bss.com");
        createdSup.setRole(Role.SUPERVISOR);
        createdSup.setEnabled(true);

        when(supervisorService.createSupervisor(any())).thenReturn(createdSup);

        mockMvc.perform(post("/api/admin/supervisors")
                        .header("Authorization", adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Field Supervisor\",\"email\":\"sup@bss.com\",\"phone\":\"9876543210\",\"password\":\"pass123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("SUPERVISOR"))
                .andExpect(jsonPath("$.enabled").value(true));

        when(authService.login(any(), any(), any())).thenReturn(
                new AuthResponse("jwt-token", 55L, "Field Supervisor", "sup@bss.com", Role.SUPERVISOR)
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sup@bss.com\",\"password\":\"pass123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SUPERVISOR"))
                .andExpect(jsonPath("$.token").value("jwt-token"));

        UserResponse applicantResp = new UserResponse();
        applicantResp.setId(77L);
        applicantResp.setEmail("public@bss.com");
        applicantResp.setRole(Role.APPLICANT);
        when(authService.register(any())).thenReturn(applicantResp);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Public User\",\"email\":\"public@bss.com\",\"phone\":\"9876543210\",\"password\":\"pass123\",\"role\":\"SUPERVISOR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("APPLICANT"));
    }

    @Test
    void supervisorAttendanceEndpointsReturnProperStatusCodesForDuplicateLockedAndUnauthorized() throws Exception {
        String supervisorJwt = bearerFor(makeUser(2L, Role.SUPERVISOR));

        AttendanceResponse created = new AttendanceResponse();
        created.setId(900L);
        created.setAttendanceDate(LocalDate.of(2026, 12, 23));
        created.setStatus(AttendanceStatus.PRESENT);
        created.setLocked(false);

        when(attendanceService.markAttendance(eq(2L), any())).thenReturn(created);

        mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":10,\"status\":\"PRESENT\",\"remarks\":\"On duty\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(900L))
                .andExpect(jsonPath("$.status").value("PRESENT"))
                .andExpect(jsonPath("$.locked").value(false));

        when(attendanceService.markAttendance(eq(2L), any()))
                .thenThrow(new DuplicateResourceException("Attendance already marked"));

        mockMvc.perform(post("/api/supervisor/attendance")
                        .header("Authorization", supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":10,\"status\":\"PRESENT\"}"))
                .andExpect(status().isConflict());

        when(attendanceService.updateAttendance(eq(2L), eq(900L), any()))
                .thenThrow(new BadRequestException("Locked after midnight IST"));

        mockMvc.perform(put("/api/supervisor/attendance/900")
                        .header("Authorization", supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ABSENT\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Locked after midnight IST"));

        when(attendanceService.updateAttendance(eq(2L), eq(901L), any()))
                .thenThrow(new AccessDeniedException("Another supervisor guard"));

        mockMvc.perform(put("/api/supervisor/attendance/901")
                        .header("Authorization", supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ABSENT\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void payrollAndSalaryEndpointsStrictlyEnforceAdminOnlyAccess() throws Exception {
        String adminJwt = bearerFor(makeUser(1L, Role.ADMIN));
        String supervisorJwt = bearerFor(makeUser(2L, Role.SUPERVISOR));
        String applicantJwt = bearerFor(makeUser(3L, Role.APPLICANT));

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/admin/payroll")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/salaries")).andExpect(status().isUnauthorized());

        // Supervisor -> 403 Forbidden
        mockMvc.perform(get("/api/admin/payroll").header("Authorization", supervisorJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/salaries").header("Authorization", supervisorJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/payroll/1/slip").header("Authorization", supervisorJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/payroll/export").header("Authorization", supervisorJwt))
                .andExpect(status().isForbidden());

        // Applicant -> 403 Forbidden
        mockMvc.perform(get("/api/admin/payroll").header("Authorization", applicantJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/salaries").header("Authorization", applicantJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/salaries")
                        .header("Authorization", applicantJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guardId\":1,\"monthlySalary\":12000,\"effectiveFrom\":\"2026-12-01\"}"))
                .andExpect(status().isForbidden());

        // Admin -> 200 OK
        when(salaryService.getAllGuardSalaryOverviews(null, null, null, null)).thenReturn(List.of());
        when(payrollService.getMonthlyPayrollDashboard(null, null, null, null, null, null, null))
                .thenReturn(new PayrollListResponse());

        mockMvc.perform(get("/api/admin/salaries").header("Authorization", adminJwt))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/payroll").header("Authorization", adminJwt))
                .andExpect(status().isOk());

        // Supervisor guard response contains NO salary fields
        SecurityGuardResponse supGuard = new SecurityGuardResponse();
        supGuard.setId(10L);
        supGuard.setEmployeeId("BSS-G-10");
        supGuard.setFullName("Ramesh");
        when(guardService.getGuardsForSupervisor(2L, null, null, null)).thenReturn(List.of(supGuard));

        mockMvc.perform(get("/api/supervisor/guards").header("Authorization", supervisorJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].monthlySalary").doesNotExist())
                .andExpect(jsonPath("$[0].perDaySalary").doesNotExist())
                .andExpect(jsonPath("$[0].otAmount").doesNotExist());
    }

    @Test
    void passwordRecoveryEndpointsPermitUnauthenticatedAccessAndStaleTokenVersionIsRejected() throws Exception {
        when(forgotPasswordService.requestPasswordResetOtp(any(), any()))
                .thenReturn(new PasswordResetMessageResponse(ForgotPasswordService.GENERIC_OTP_RESPONSE));
        when(forgotPasswordService.resendOtp(any(), any()))
                .thenReturn(new PasswordResetMessageResponse(ForgotPasswordService.GENERIC_OTP_RESPONSE));
        when(forgotPasswordService.verifyOtp(any(), any(), any()))
                .thenReturn(new VerifyOtpResponse(true, "reset-tok", 600L, "OK"));
        when(forgotPasswordService.resetPassword(any(), any()))
                .thenReturn(new PasswordResetMessageResponse(ForgotPasswordService.GENERIC_PASSWORD_RESET_SUCCESS));

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@bss.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ForgotPasswordService.GENERIC_OTP_RESPONSE));

        mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@bss.com\",\"otp\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resetToken").value("reset-tok"));

        mockMvc.perform(post("/api/auth/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@bss.com\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resetToken\":\"reset-tok\",\"newPassword\":\"valid new passphrase 15\",\"confirmPassword\":\"valid new passphrase 15\"}"))
                .andExpect(status().isOk());

        // Stale JWT (tokenVersion = 0 when user DB record is now tokenVersion = 1) must be rejected with 401
        User oldStateUser = makeUser(88L, Role.ADMIN);
        oldStateUser.setTokenVersion(0);
        String staleJwt = "Bearer " + jwtTokenProvider.generateTokenFromUser(oldStateUser);

        User updatedUser = makeUser(88L, Role.ADMIN);
        updatedUser.setTokenVersion(1);
        when(customUserDetailsService.loadUserById(88L)).thenReturn(UserPrincipal.create(updatedUser));

        mockMvc.perform(get("/api/admin/supervisors").header("Authorization", staleJwt))
                .andExpect(status().isUnauthorized());
    }
}
