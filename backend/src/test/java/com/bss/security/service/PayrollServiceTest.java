package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.ApprovePayrollRequest;
import com.bss.security.dto.request.GeneratePayrollRequest;
import com.bss.security.dto.request.MarkPayrollPaidRequest;
import com.bss.security.dto.response.PayrollResponse;
import com.bss.security.entity.*;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PayrollServiceTest {

    @Mock
    private PayrollRepository payrollRepository;
    @Mock
    private PayrollPolicyRepository policyRepository;
    @Mock
    private EmployeeSalaryService salaryService;
    @Mock
    private SecurityGuardRepository guardRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private UserRepository userRepository;

    private PayrollService payrollService;
    private PayrollPolicy configuredPolicy;
    private User adminUser;

    // 2026-12-31 23:00 IST so November 2026 is fully completed and December 2026 is full 31 days
    private static final Instant FIXED_END_OF_DEC_2026 =
            ZonedDateTime.of(2026, 12, 31, 23, 0, 0, 0, TimeConfig.IST_ZONE).toInstant();

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        payrollService = new PayrollService(
                payrollRepository,
                policyRepository,
                salaryService,
                guardRepository,
                attendanceRepository,
                userRepository,
                mapper,
                Clock.fixed(FIXED_END_OF_DEC_2026, ZoneOffset.UTC)
        );

        adminUser = new User("Admin", "admin@bss.com", "9999999999", "hash", Role.ADMIN);
        adminUser.setId(1L);

        configuredPolicy = new PayrollPolicy();
        configuredPolicy.setId(1L);
        configuredPolicy.setSalaryDivisor(30);
        configuredPolicy.setLeavePayFactor(new BigDecimal("0.00"));
        configuredPolicy.setHalfDayPayFactor(new BigDecimal("0.50"));
        configuredPolicy.setPaidHolidayPayFactor(new BigDecimal("1.00"));
        configuredPolicy.setDefaultPaidHolidays(0);
        configuredPolicy.setOvertimeDayMultiplier(new BigDecimal("1.00"));
        configuredPolicy.setConfigured(true);
    }

    private SecurityGuard makeGuard(Long id, String empId, String name, LocalDate joiningDate) {
        SecurityGuard guard = new SecurityGuard(
                empId, name, "9000000001", "Site A", null, joiningDate, true);
        guard.setId(id);
        return guard;
    }

    private EmployeeSalary makeSalary(Long id, SecurityGuard guard, String amount) {
        EmployeeSalary sal = new EmployeeSalary();
        sal.setId(id);
        sal.setGuard(guard);
        sal.setMonthlySalary(new BigDecimal(amount));
        sal.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        return sal;
    }

    private List<Attendance> buildMonthAttendance(
            SecurityGuard guard, LocalDate startDate, int presentDays, int otDays, int absentDays) {
        List<Attendance> list = new ArrayList<>();
        LocalDate d = startDate;
        for (int i = 0; i < presentDays; i++) {
            int ot = i < otDays ? 1 : 0;
            list.add(new Attendance(guard, adminUser, d, AttendanceStatus.PRESENT, ot, null));
            d = d.plusDays(1);
        }
        for (int i = 0; i < absentDays; i++) {
            list.add(new Attendance(guard, adminUser, d, AttendanceStatus.ABSENT, 0, null));
            d = d.plusDays(1);
        }
        return list;
    }

    @Test
    void verifiesAllThreeCompanyCalculationExamplesWithoutIntermediateRounding() {
        // Example 1: 12000, Present 21, OT 1 -> Working 8400, OT 400, Total 8800
        PayrollResponse ex1 = runDraftCalc(1L, "BSS-G-1", "Guard 1", "12000.00", 2026, 11,
                buildMonthAttendance(makeGuard(1L, "BSS-G-1", "Guard 1", LocalDate.of(2026, 1, 1)),
                        LocalDate.of(2026, 11, 1), 21, 1, 9));
        assertThat(ex1.getTotalPayableDays()).isEqualByComparingTo("22.00");
        assertThat(ex1.getWorkingSalary()).isEqualByComparingTo("8400.00");
        assertThat(ex1.getOtAmount()).isEqualByComparingTo("400.00");
        assertThat(ex1.getTotalEarnedSalary()).isEqualByComparingTo("8800.00");

        // Example 2: 10000, Present 23, OT 3 -> Payable Days 26, Total 8666.67 (not 8666.58!)
        PayrollResponse ex2 = runDraftCalc(2L, "BSS-G-2", "Guard 2", "10000.00", 2026, 11,
                buildMonthAttendance(makeGuard(2L, "BSS-G-2", "Guard 2", LocalDate.of(2026, 1, 1)),
                        LocalDate.of(2026, 11, 1), 23, 3, 7));
        assertThat(ex2.getPerDaySalary()).isEqualByComparingTo("333.33");
        assertThat(ex2.getTotalPayableDays()).isEqualByComparingTo("26.00");
        assertThat(ex2.getTotalEarnedSalary()).isEqualByComparingTo("8666.67");

        // Example 3: 15000, Present 28, OT 5 -> Payable Days 33 (exceeds 30), Total 16500.00
        PayrollResponse ex3 = runDraftCalc(3L, "BSS-G-3", "Guard 3", "15000.00", 2026, 11,
                buildMonthAttendance(makeGuard(3L, "BSS-G-3", "Guard 3", LocalDate.of(2026, 1, 1)),
                        LocalDate.of(2026, 11, 1), 28, 5, 2));
        assertThat(ex3.getTotalPayableDays()).isEqualByComparingTo("33.00");
        assertThat(ex3.getWorkingSalary()).isEqualByComparingTo("14000.00");
        assertThat(ex3.getOtAmount()).isEqualByComparingTo("2500.00");
        assertThat(ex3.getTotalEarnedSalary()).isEqualByComparingTo("16500.00");
    }

    @Test
    void midMonthJoiningDoesNotFlagPreJoiningDaysAndMissingDaysAreNotTreatedAsAbsent() {
        // Guard joins on Nov 20, 2026 (11 expected days: Nov 20..Nov 30).
        // Marked 9 days PRESENT, 2 days missing (Nov 29, Nov 30 unmarked).
        SecurityGuard midJoiner = makeGuard(10L, "BSS-G-10", "Mid Joiner", LocalDate.of(2026, 11, 20));
        EmployeeSalary sal = makeSalary(10L, midJoiner, "12000.00");
        List<Attendance> marked9 = buildMonthAttendance(midJoiner, LocalDate.of(2026, 11, 20), 9, 0, 0);

        when(guardRepository.findById(10L)).thenReturn(Optional.of(midJoiner));
        when(payrollRepository.existsByGuardIdAndPayrollYearAndPayrollMonth(10L, 2026, 11)).thenReturn(false);
        when(policyRepository.findTopByOrderByIdAsc()).thenReturn(Optional.of(configuredPolicy));
        when(salaryService.resolveSalaryForPeriod(10L, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(Optional.of(sal));
        when(attendanceRepository.findByGuardIdAndDateBetweenWithDetails(
                10L, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(marked9);
        when(payrollRepository.saveAndFlush(any(Payroll.class))).thenAnswer(inv -> {
            Payroll p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });

        GeneratePayrollRequest req = new GeneratePayrollRequest();
        req.setGuardId(10L);
        req.setYear(2026);
        req.setMonth(11);

        PayrollResponse res = payrollService.createGuardDraftPayroll(req);
        assertThat(res.getExpectedDays()).isEqualTo(11);
        assertThat(res.getPresentDays()).isEqualTo(9);
        assertThat(res.getAbsentDays()).isEqualTo(0); // Missing attendance NOT treated as absent
        assertThat(res.getMissingAttendanceDays()).isEqualTo(2);
        assertThat(res.isIncompleteAttendance()).isTrue();
        assertThat(res.getTotalEarnedSalary()).isEqualByComparingTo("3600.00"); // 12000 * 9 / 30

        // Approval blocked without explicit incomplete-attendance review acknowledgement
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        Payroll incompleteEntity = new Payroll();
        incompleteEntity.setId(99L);
        incompleteEntity.setGuard(midJoiner);
        incompleteEntity.setPayrollYear(2026);
        incompleteEntity.setPayrollMonth(11);
        incompleteEntity.setGuardNameSnapshot("Mid Joiner");
        incompleteEntity.setStatus(PayrollStatus.DRAFT);
        incompleteEntity.setIncompleteAttendance(true);
        incompleteEntity.setMissingAttendanceDays(2);
        when(payrollRepository.findByIdWithDetails(99L)).thenReturn(Optional.of(incompleteEntity));

        assertThatThrownBy(() -> payrollService.approvePayroll(99L, 1L, new ApprovePayrollRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("incomplete attendance");

        ApprovePayrollRequest ackReq = new ApprovePayrollRequest();
        ackReq.setAcknowledgeIncompleteAttendance(true);
        ackReq.setReviewNotes("Verified missing 2 days with field supervisor");
        PayrollResponse approved = payrollService.approvePayroll(99L, 1L, ackReq);
        assertThat(approved.getStatus()).isEqualTo(PayrollStatus.APPROVED);
    }

    @Test
    void policyConfigurationRequiredBeforeApprovalAndLockedPayrollsPreventModificationAndDuplicate() {
        SecurityGuard guard = makeGuard(5L, "BSS-G-5", "Guard 5", LocalDate.of(2026, 1, 1));
        Payroll draft = new Payroll();
        draft.setId(50L);
        draft.setGuard(guard);
        draft.setPayrollYear(2026);
        draft.setPayrollMonth(11);
        draft.setStatus(PayrollStatus.DRAFT);

        PayrollPolicy unconfigured = new PayrollPolicy();
        unconfigured.setConfigured(false);
        when(policyRepository.findTopByOrderByIdAsc()).thenReturn(Optional.of(unconfigured));

        assertThatThrownBy(() -> payrollService.approvePayroll(50L, 1L, new ApprovePayrollRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Payroll policy must be configured");

        // Mark paid requires APPROVED first
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        when(payrollRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(draft));
        MarkPayrollPaidRequest paidReq = new MarkPayrollPaidRequest();
        paidReq.setPaymentDate(LocalDate.of(2026, 12, 1));
        paidReq.setPaymentMethod("NEFT");
        paidReq.setPaymentReferenceNumber("UTR-123");

        assertThatThrownBy(() -> payrollService.markPayrollPaid(50L, 1L, paidReq))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("APPROVED");

        // Recalculate rejected when APPROVED
        draft.setStatus(PayrollStatus.APPROVED);
        assertThatThrownBy(() -> payrollService.recalculateDraftPayroll(50L, 0))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("locked");

        // Duplicate payroll creation rejected
        when(guardRepository.findById(5L)).thenReturn(Optional.of(guard));
        when(payrollRepository.existsByGuardIdAndPayrollYearAndPayrollMonth(5L, 2026, 11)).thenReturn(true);
        GeneratePayrollRequest dupReq = new GeneratePayrollRequest();
        dupReq.setGuardId(5L);
        dupReq.setYear(2026);
        dupReq.setMonth(11);

        assertThatThrownBy(() -> payrollService.createGuardDraftPayroll(dupReq))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");
    }

    private PayrollResponse runDraftCalc(Long id, String empId, String name, String monthlySal,
                                         int year, int month, List<Attendance> attendances) {
        SecurityGuard guard = makeGuard(id, empId, name, LocalDate.of(2026, 1, 1));
        EmployeeSalary sal = makeSalary(id, guard, monthlySal);
        YearMonth ym = YearMonth.of(year, month);

        when(guardRepository.findById(id)).thenReturn(Optional.of(guard));
        when(payrollRepository.existsByGuardIdAndPayrollYearAndPayrollMonth(id, year, month)).thenReturn(false);
        when(policyRepository.findTopByOrderByIdAsc()).thenReturn(Optional.of(configuredPolicy));
        when(salaryService.resolveSalaryForPeriod(id, ym.atDay(1), ym.atEndOfMonth())).thenReturn(Optional.of(sal));
        when(attendanceRepository.findByGuardIdAndDateBetweenWithDetails(id, ym.atDay(1), ym.atEndOfMonth()))
                .thenReturn(attendances);
        when(payrollRepository.saveAndFlush(any(Payroll.class))).thenAnswer(inv -> {
            Payroll p = inv.getArgument(0);
            p.setId(id * 10);
            return p;
        });

        GeneratePayrollRequest req = new GeneratePayrollRequest();
        req.setGuardId(id);
        req.setYear(year);
        req.setMonth(month);
        return payrollService.createGuardDraftPayroll(req);
    }
}
