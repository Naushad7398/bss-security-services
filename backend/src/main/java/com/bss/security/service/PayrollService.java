package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.ApprovePayrollRequest;
import com.bss.security.dto.request.ConfigurePayrollPolicyRequest;
import com.bss.security.dto.request.GeneratePayrollRequest;
import com.bss.security.dto.request.MarkPayrollPaidRequest;
import com.bss.security.dto.response.*;
import com.bss.security.entity.*;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.exception.ResourceNotFoundException;
import com.bss.security.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PayrollService {

    private final PayrollRepository payrollRepository;
    private final PayrollPolicyRepository policyRepository;
    private final EmployeeSalaryService salaryService;
    private final SecurityGuardRepository guardRepository;
    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public PayrollService(PayrollRepository payrollRepository,
                          PayrollPolicyRepository policyRepository,
                          EmployeeSalaryService salaryService,
                          SecurityGuardRepository guardRepository,
                          AttendanceRepository attendanceRepository,
                          UserRepository userRepository,
                          ObjectMapper objectMapper,
                          Clock attendanceClock) {
        this.payrollRepository = payrollRepository;
        this.policyRepository = policyRepository;
        this.salaryService = salaryService;
        this.guardRepository = guardRepository;
        this.attendanceRepository = attendanceRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.clock = attendanceClock;
    }

    @Transactional
    public PayrollPolicyResponse getPayrollPolicy() {
        return PayrollPolicyResponse.fromEntity(getOrCreatePolicyEntity());
    }

    @Transactional
    public PayrollPolicyResponse configurePayrollPolicy(Long adminId, ConfigurePayrollPolicyRequest request) {
        User admin = loadAdmin(adminId);
        PayrollPolicy policy = getOrCreatePolicyEntity();

        if (StringUtils.hasText(request.getPolicyName())) {
            policy.setPolicyName(request.getPolicyName().trim());
        }
        policy.setSalaryDivisor(request.getSalaryDivisor());
        policy.setLeavePayFactor(request.getLeavePayFactor().setScale(2, RoundingMode.HALF_UP));
        policy.setHalfDayPayFactor(request.getHalfDayPayFactor().setScale(2, RoundingMode.HALF_UP));
        policy.setPaidHolidayPayFactor(request.getPaidHolidayPayFactor().setScale(2, RoundingMode.HALF_UP));
        policy.setDefaultPaidHolidays(request.getDefaultPaidHolidays());
        policy.setOvertimeDayMultiplier(request.getOvertimeDayMultiplier().setScale(2, RoundingMode.HALF_UP));
        policy.setStatutoryOtRuleNote(StringUtils.hasText(request.getStatutoryOtRuleNote())
                ? request.getStatutoryOtRuleNote().trim()
                : policy.getStatutoryOtRuleNote());
        policy.setConfigured(true);
        policy.setConfiguredByAdmin(admin);
        policy.setConfiguredAt(nowIst());

        PayrollPolicy saved = policyRepository.saveAndFlush(policy);
        return PayrollPolicyResponse.fromEntity(saved);
    }

    @Transactional
    public PayrollResponse createGuardDraftPayroll(GeneratePayrollRequest request) {
        if (request.getGuardId() == null) {
            throw new BadRequestException("Guard ID is required to create an individual guard payroll");
        }
        YearMonth period = resolveYearMonth(request.getYear(), request.getMonth());
        SecurityGuard guard = guardRepository.findById(request.getGuardId())
                .orElseThrow(() -> new ResourceNotFoundException("Security guard not found with id: " + request.getGuardId()));

        if (payrollRepository.existsByGuardIdAndPayrollYearAndPayrollMonth(
                guard.getId(), period.getYear(), period.getMonthValue())) {
            throw new DuplicateResourceException(
                    "Payroll already exists for guard " + guard.getEmployeeId()
                            + " for " + formatMonthName(period));
        }

        if (guard.getJoiningDate() != null && guard.getJoiningDate().isAfter(period.atEndOfMonth())) {
            throw new BadRequestException(
                    "Guard joined on " + guard.getJoiningDate() + ", which is after " + formatMonthName(period));
        }

        PayrollPolicy policy = getOrCreatePolicyEntity();
        int paidHolidays = request.getPaidHolidayDays() != null
                ? request.getPaidHolidayDays()
                : policy.getDefaultPaidHolidays();

        Payroll payroll = new Payroll();
        calculateAndPopulateSnapshot(payroll, guard, period, policy, paidHolidays, true);
        Payroll saved = payrollRepository.saveAndFlush(payroll);
        return toResponse(saved, true);
    }

    @Transactional
    public PayrollGenerationResultResponse generateOrRefreshMonthlyPayroll(GeneratePayrollRequest request) {
        YearMonth period = resolveYearMonth(request.getYear(), request.getMonth());
        LocalDate periodStart = period.atDay(1);
        LocalDate periodEnd = period.atEndOfMonth();

        PayrollPolicy policy = getOrCreatePolicyEntity();
        int paidHolidays = request.getPaidHolidayDays() != null
                ? request.getPaidHolidayDays()
                : policy.getDefaultPaidHolidays();

        List<SecurityGuard> targetGuards;
        if (request.getGuardId() != null) {
            SecurityGuard singleGuard = guardRepository.findById(request.getGuardId())
                    .orElseThrow(() -> new ResourceNotFoundException("Security guard not found with id: " + request.getGuardId()));
            targetGuards = List.of(singleGuard);
        } else {
            targetGuards = guardRepository.findAllWithSupervisorOrderByCreatedAtDesc();
        }

        int created = 0;
        int recalculated = 0;
        int skippedLocked = 0;
        int skippedNotJoined = 0;
        List<String> withoutSalary = new ArrayList<>();

        for (SecurityGuard guard : targetGuards) {
            if (guard.getJoiningDate() != null && guard.getJoiningDate().isAfter(periodEnd)) {
                skippedNotJoined++;
                continue;
            }

            List<Attendance> guardAttendances = attendanceRepository.findByGuardIdAndDateBetweenWithDetails(
                    guard.getId(), periodStart, periodEnd);

            // Include active guards and inactive guards only if they have attendance or existing payroll in that month
            Optional<Payroll> existingOpt = payrollRepository.findByGuardIdAndPayrollYearAndPayrollMonth(
                    guard.getId(), period.getYear(), period.getMonthValue());

            if (!guard.isActive() && guardAttendances.isEmpty() && existingOpt.isEmpty()) {
                continue;
            }

            if (existingOpt.isPresent()) {
                Payroll existing = existingOpt.get();
                if (existing.getStatus() != PayrollStatus.DRAFT) {
                    skippedLocked++;
                    continue;
                }
                Optional<EmployeeSalary> salOpt = salaryService.resolveSalaryForPeriod(guard.getId(), periodStart, periodEnd);
                if (salOpt.isEmpty()) {
                    withoutSalary.add(guard.getEmployeeId() + " - " + guard.getFullName());
                    continue;
                }
                calculateAndPopulateSnapshot(existing, guard, period, policy, paidHolidays, salOpt.get(), guardAttendances);
                payrollRepository.save(existing);
                recalculated++;
            } else {
                Optional<EmployeeSalary> salOpt = salaryService.resolveSalaryForPeriod(guard.getId(), periodStart, periodEnd);
                if (salOpt.isEmpty()) {
                    withoutSalary.add(guard.getEmployeeId() + " - " + guard.getFullName());
                    continue;
                }
                Payroll fresh = new Payroll();
                calculateAndPopulateSnapshot(fresh, guard, period, policy, paidHolidays, salOpt.get(), guardAttendances);
                payrollRepository.save(fresh);
                created++;
            }
        }

        payrollRepository.flush();

        PayrollGenerationResultResponse result = new PayrollGenerationResultResponse();
        result.setYear(period.getYear());
        result.setMonth(period.getMonthValue());
        result.setCreatedCount(created);
        result.setRecalculatedCount(recalculated);
        result.setSkippedLockedCount(skippedLocked);
        result.setSkippedNotJoinedCount(skippedNotJoined);
        result.setGuardsWithoutSalaryCount(withoutSalary.size());
        result.setGuardsWithoutSalary(withoutSalary);
        result.setMessage(String.format(
                "Payroll processed for %s: %d created, %d draft recalculated, %d locked (approved/paid) preserved.",
                formatMonthName(period), created, recalculated, skippedLocked));
        return result;
    }

    @Transactional
    public PayrollResponse recalculateDraftPayroll(Long payrollId, Integer paidHolidayDaysOverride) {
        Payroll payroll = payrollRepository.findByIdWithDetails(payrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found with id: " + payrollId));

        if (payroll.getStatus() != PayrollStatus.DRAFT) {
            throw new BadRequestException(
                    "Cannot recalculate payroll in " + payroll.getStatus()
                            + " status. Approved and paid payroll calculations are locked.");
        }

        PayrollPolicy policy = getOrCreatePolicyEntity();
        int paidHolidays = paidHolidayDaysOverride != null
                ? paidHolidayDaysOverride
                : payroll.getPaidHolidayDays();

        YearMonth period = YearMonth.of(payroll.getPayrollYear(), payroll.getPayrollMonth());
        calculateAndPopulateSnapshot(payroll, payroll.getGuard(), period, policy, paidHolidays, false);
        Payroll saved = payrollRepository.saveAndFlush(payroll);
        return toResponse(saved, true);
    }

    @Transactional
    public PayrollResponse approvePayroll(Long payrollId, Long adminId, ApprovePayrollRequest request) {
        PayrollPolicy policy = getOrCreatePolicyEntity();
        if (!policy.isConfigured()) {
            throw new BadRequestException(
                    "Payroll policy must be configured and confirmed before final payroll approval.");
        }

        User admin = loadAdmin(adminId);
        Payroll payroll = payrollRepository.findByIdWithDetails(payrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found with id: " + payrollId));

        if (payroll.getStatus() == PayrollStatus.APPROVED || payroll.getStatus() == PayrollStatus.PAID) {
            throw new BadRequestException("Payroll is already in " + payroll.getStatus() + " status.");
        }

        if (payroll.isIncompleteAttendance()
                && (request == null || !request.isAcknowledgeIncompleteAttendance())) {
            throw new BadRequestException(
                    "Payroll for " + payroll.getGuardNameSnapshot() + " has "
                            + payroll.getMissingAttendanceDays()
                            + " incomplete attendance day(s) flagged for review. Confirm review acknowledgement before approval.");
        }

        payroll.setStatus(PayrollStatus.APPROVED);
        payroll.setApprovedAt(nowIst());
        payroll.setApprovedByAdmin(admin);
        if (request != null && StringUtils.hasText(request.getReviewNotes())) {
            payroll.setReviewNotes(request.getReviewNotes().trim());
        }

        Payroll saved = payrollRepository.saveAndFlush(payroll);
        return toResponse(saved, true);
    }

    @Transactional
    public PayrollResponse markPayrollPaid(Long payrollId, Long adminId, MarkPayrollPaidRequest request) {
        User admin = loadAdmin(adminId);
        Payroll payroll = payrollRepository.findByIdWithDetails(payrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found with id: " + payrollId));

        if (payroll.getStatus() == PayrollStatus.DRAFT) {
            throw new BadRequestException("Payroll must be APPROVED before it can be marked as PAID.");
        }
        if (payroll.getStatus() == PayrollStatus.PAID) {
            throw new BadRequestException("Payroll has already been marked as PAID.");
        }

        payroll.setStatus(PayrollStatus.PAID);
        payroll.setPaymentDate(request.getPaymentDate());
        payroll.setPaymentMethod(request.getPaymentMethod().trim());
        payroll.setPaymentReferenceNumber(request.getPaymentReferenceNumber().trim());
        payroll.setPaymentNotes(StringUtils.hasText(request.getPaymentNotes())
                ? request.getPaymentNotes().trim()
                : null);
        payroll.setPaidAt(nowIst());
        payroll.setPaidByAdmin(admin);

        Payroll saved = payrollRepository.saveAndFlush(payroll);
        return toResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public PayrollListResponse getMonthlyPayrollDashboard(
            Integer year,
            Integer month,
            String employeeName,
            String employeeId,
            Long supervisorId,
            String site,
            PayrollStatus statusFilter) {

        LocalDate todayIst = LocalDate.now(clock.withZone(TimeConfig.IST_ZONE));
        int resolvedYear = year != null ? year : todayIst.getYear();
        int resolvedMonth = month != null ? month : todayIst.getMonthValue();
        YearMonth period = resolveYearMonth(resolvedYear, resolvedMonth);
        LocalDate periodStart = period.atDay(1);
        LocalDate periodEnd = period.atEndOfMonth();

        PayrollPolicy policy = policyRepository.findTopByOrderByIdAsc().orElseGet(PayrollPolicy::new);

        List<Payroll> allPayrolls = payrollRepository.findByPeriodWithDetails(period.getYear(), period.getMonthValue());
        List<PayrollResponse> filtered = filterPayrolls(
                allPayrolls, employeeName, employeeId, supervisorId, site, statusFilter)
                .stream()
                .map(p -> toResponse(p, false))
                .collect(Collectors.toList());

        List<SecurityGuard> guards = guardRepository.findAllWithSupervisorOrderByCreatedAtDesc();
        List<String> withoutSalary = new ArrayList<>();
        for (SecurityGuard guard : guards) {
            if (!guard.isActive()) continue;
            if (guard.getJoiningDate() != null && guard.getJoiningDate().isAfter(periodEnd)) continue;
            if (salaryService.resolveSalaryForPeriod(guard.getId(), periodStart, periodEnd).isEmpty()) {
                withoutSalary.add(guard.getEmployeeId() + " - " + guard.getFullName());
            }
        }

        PayrollDashboardSummaryResponse summary = buildSummary(filtered);

        PayrollListResponse response = new PayrollListResponse();
        response.setYear(period.getYear());
        response.setMonth(period.getMonthValue());
        response.setMonthName(formatMonthName(period));
        response.setPolicyConfigured(policy.isConfigured());
        response.setPolicy(PayrollPolicyResponse.fromEntity(policy));
        response.setSummary(summary);
        response.setPayrolls(filtered);
        response.setGuardsWithoutSalary(withoutSalary);
        return response;
    }

    @Transactional(readOnly = true)
    public PayrollResponse getPayrollDetails(Long payrollId) {
        Payroll payroll = payrollRepository.findByIdWithDetails(payrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found with id: " + payrollId));
        return toResponse(payroll, true);
    }

    @Transactional(readOnly = true)
    public Payroll getPayrollEntityForExport(Long payrollId) {
        return payrollRepository.findByIdWithDetails(payrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found with id: " + payrollId));
    }

    private void calculateAndPopulateSnapshot(
            Payroll payroll,
            SecurityGuard guard,
            YearMonth period,
            PayrollPolicy policy,
            int paidHolidayDays,
            boolean failIfNoSalary) {

        LocalDate periodStart = period.atDay(1);
        LocalDate periodEnd = period.atEndOfMonth();

        EmployeeSalary salary = salaryService.resolveSalaryForPeriod(guard.getId(), periodStart, periodEnd)
                .orElseThrow(() -> new BadRequestException(
                        "Monthly salary is not configured for guard " + guard.getEmployeeId()
                                + " (" + guard.getFullName() + ") for " + formatMonthName(period)));

        List<Attendance> guardAttendances = attendanceRepository.findByGuardIdAndDateBetweenWithDetails(
                guard.getId(), periodStart, periodEnd);

        calculateAndPopulateSnapshot(payroll, guard, period, policy, paidHolidayDays, salary, guardAttendances);
    }

    private void calculateAndPopulateSnapshot(
            Payroll payroll,
            SecurityGuard guard,
            YearMonth period,
            PayrollPolicy policy,
            int paidHolidayDays,
            EmployeeSalary salary,
            List<Attendance> guardAttendances) {

        LocalDate periodStart = period.atDay(1);
        LocalDate periodEnd = period.atEndOfMonth();
        LocalDate todayIst = LocalDate.now(clock.withZone(TimeConfig.IST_ZONE));

        LocalDate joiningDate = guard.getJoiningDate() != null ? guard.getJoiningDate() : periodStart;
        LocalDate effectiveStart = joiningDate.isAfter(periodStart) ? joiningDate : periodStart;
        LocalDate evaluationEnd = periodEnd.isAfter(todayIst) ? todayIst : periodEnd;

        Map<LocalDate, Attendance> attendanceByDate = guardAttendances.stream()
                .filter(a -> !a.getAttendanceDate().isBefore(effectiveStart) && !a.getAttendanceDate().isAfter(periodEnd))
                .collect(Collectors.toMap(Attendance::getAttendanceDate, Function.identity(), (a, b) -> a));

        int presentDays = 0;
        int absentDays = 0;
        int leaveDays = 0;
        int halfDayCount = 0;
        int totalOt = 0;
        int expectedDays = 0;
        int rawMissingDays = 0;

        List<PayrollDailyBreakdownItem> breakdown = new ArrayList<>();
        for (int day = 1; day <= period.lengthOfMonth(); day++) {
            LocalDate date = period.atDay(day);
            String dayOfWeek = date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);

            if (date.isBefore(joiningDate)) {
                breakdown.add(new PayrollDailyBreakdownItem(
                        date, dayOfWeek, "BEFORE_JOINING", 0, "Joined on " + joiningDate, null, true));
                continue;
            }
            if (date.isAfter(todayIst)) {
                breakdown.add(new PayrollDailyBreakdownItem(
                        date, dayOfWeek, "FUTURE", 0, "Future calendar date", null, false));
                continue;
            }

            expectedDays++;
            Attendance att = attendanceByDate.get(date);
            if (att != null) {
                totalOt += att.getOvertimeCount();
                switch (att.getStatus()) {
                    case PRESENT -> presentDays++;
                    case ABSENT -> absentDays++;
                    case LEAVE -> leaveDays++;
                    case HALF_DAY -> halfDayCount++;
                }
                breakdown.add(new PayrollDailyBreakdownItem(
                        date,
                        dayOfWeek,
                        att.getStatus().name(),
                        att.getOvertimeCount(),
                        att.getRemarks(),
                        att.getSupervisor() != null ? att.getSupervisor().getFullName() : null,
                        !date.equals(todayIst)
                ));
            } else {
                // Missing attendance is NEVER converted into ABSENT; flag it explicitly for Admin review.
                rawMissingDays++;
                breakdown.add(new PayrollDailyBreakdownItem(
                        date, dayOfWeek, "MISSING", 0, "Attendance not recorded", null, !date.equals(todayIst)));
            }
        }

        int missingAttendanceDays = Math.max(0, rawMissingDays - paidHolidayDays);
        boolean incompleteAttendance = missingAttendanceDays > 0 || evaluationEnd.isBefore(periodEnd);

        // Unrounded intermediate factors -> exact fractional products -> round final money amounts HALF_UP to 2 decimals
        BigDecimal monthlySalary = salary.getMonthlySalary().setScale(2, RoundingMode.HALF_UP);
        BigDecimal divisor = BigDecimal.valueOf(policy.getSalaryDivisor());

        BigDecimal rawPayableAttendance = BigDecimal.valueOf(presentDays)
                .add(BigDecimal.valueOf(halfDayCount).multiply(policy.getHalfDayPayFactor()))
                .add(BigDecimal.valueOf(leaveDays).multiply(policy.getLeavePayFactor()))
                .add(BigDecimal.valueOf(paidHolidayDays).multiply(policy.getPaidHolidayPayFactor()));

        BigDecimal rawOtUnits = BigDecimal.valueOf(totalOt)
                .multiply(policy.getOvertimeDayMultiplier());

        BigDecimal rawTotalPayableDays = rawPayableAttendance.add(rawOtUnits);

        BigDecimal perDaySalaryDisplay = monthlySalary.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal workingSalary = monthlySalary.multiply(rawPayableAttendance)
                .divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal otAmount = monthlySalary.multiply(rawOtUnits)
                .divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal totalEarnedSalary = monthlySalary.multiply(rawTotalPayableDays)
                .divide(divisor, 2, RoundingMode.HALF_UP);

        payroll.setGuard(guard);
        payroll.setPayrollYear(period.getYear());
        payroll.setPayrollMonth(period.getMonthValue());
        if (payroll.getStatus() == null) {
            payroll.setStatus(PayrollStatus.DRAFT);
        }

        // Guard & Supervisor snapshots
        payroll.setEmployeeIdSnapshot(guard.getEmployeeId());
        payroll.setGuardNameSnapshot(guard.getFullName());
        payroll.setDeploymentSiteSnapshot(guard.getDeploymentSite());
        payroll.setDesignationSnapshot(guard.getDesignation());
        payroll.setSupervisorIdSnapshot(guard.getSupervisor() != null ? guard.getSupervisor().getId() : null);
        payroll.setSupervisorNameSnapshot(guard.getSupervisor() != null ? guard.getSupervisor().getFullName() : null);
        payroll.setJoiningDateSnapshot(joiningDate);

        // Salary & Policy snapshots
        payroll.setEmployeeSalary(salary);
        payroll.setMonthlySalary(monthlySalary);
        payroll.setPerDaySalary(perDaySalaryDisplay);
        payroll.setSalaryDivisor(policy.getSalaryDivisor());
        payroll.setLeavePayFactor(policy.getLeavePayFactor());
        payroll.setHalfDayPayFactor(policy.getHalfDayPayFactor());
        payroll.setPaidHolidayPayFactor(policy.getPaidHolidayPayFactor());
        payroll.setOvertimeDayMultiplier(policy.getOvertimeDayMultiplier());

        // Attendance & Monetary snapshots
        payroll.setExpectedDays(expectedDays);
        payroll.setPresentDays(presentDays);
        payroll.setAbsentDays(absentDays);
        payroll.setLeaveDays(leaveDays);
        payroll.setHalfDayCount(halfDayCount);
        payroll.setPaidHolidayDays(paidHolidayDays);
        payroll.setTotalOt(totalOt);
        payroll.setMissingAttendanceDays(missingAttendanceDays);
        payroll.setIncompleteAttendance(incompleteAttendance);
        payroll.setPayableAttendanceDays(rawPayableAttendance.setScale(2, RoundingMode.HALF_UP));
        payroll.setTotalPayableDays(rawTotalPayableDays.setScale(2, RoundingMode.HALF_UP));

        payroll.setWorkingSalary(workingSalary);
        payroll.setOtAmount(otAmount);
        payroll.setTotalEarnedSalary(totalEarnedSalary);
        payroll.setCalculatedAt(nowIst());
        payroll.setAttendanceBreakdownJson(serializeBreakdown(breakdown));
    }

    private List<Payroll> filterPayrolls(
            List<Payroll> payrolls,
            String employeeName,
            String employeeId,
            Long supervisorId,
            String site,
            PayrollStatus statusFilter) {

        String nameFilter = StringUtils.hasText(employeeName) ? employeeName.trim().toLowerCase() : null;
        String empIdFilter = StringUtils.hasText(employeeId) ? employeeId.trim().toLowerCase() : null;
        String siteFilter = StringUtils.hasText(site) ? site.trim().toLowerCase() : null;

        return payrolls.stream()
                .filter(p -> statusFilter == null || p.getStatus() == statusFilter)
                .filter(p -> nameFilter == null
                        || (p.getGuardNameSnapshot() != null
                            && p.getGuardNameSnapshot().toLowerCase().contains(nameFilter)))
                .filter(p -> empIdFilter == null
                        || (p.getEmployeeIdSnapshot() != null
                            && p.getEmployeeIdSnapshot().toLowerCase().contains(empIdFilter)))
                .filter(p -> {
                    if (supervisorId == null) return true;
                    if (supervisorId == 0L) return p.getSupervisorIdSnapshot() == null;
                    return supervisorId.equals(p.getSupervisorIdSnapshot());
                })
                .filter(p -> siteFilter == null
                        || (p.getDeploymentSiteSnapshot() != null
                            && p.getDeploymentSiteSnapshot().toLowerCase().equals(siteFilter))
                        || (p.getDeploymentSiteSnapshot() != null
                            && p.getDeploymentSiteSnapshot().toLowerCase().contains(siteFilter)))
                .collect(Collectors.toList());
    }

    private PayrollDashboardSummaryResponse buildSummary(List<PayrollResponse> rows) {
        PayrollDashboardSummaryResponse s = new PayrollDashboardSummaryResponse();
        s.setTotalEmployees(rows.size());

        BigDecimal workingDays = BigDecimal.ZERO;
        long totalOt = 0;
        BigDecimal totalPayable = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal pending = BigDecimal.ZERO;
        long incomplete = 0;
        long drafts = 0;
        long approved = 0;
        long paid = 0;

        for (PayrollResponse p : rows) {
            if (p.getPayableAttendanceDays() != null) {
                workingDays = workingDays.add(p.getPayableAttendanceDays());
            }
            totalOt += p.getTotalOt();
            if (p.getTotalEarnedSalary() != null) {
                totalPayable = totalPayable.add(p.getTotalEarnedSalary());
                if (p.getStatus() == PayrollStatus.PAID) {
                    totalPaid = totalPaid.add(p.getTotalEarnedSalary());
                } else {
                    pending = pending.add(p.getTotalEarnedSalary());
                }
            }
            if (p.isIncompleteAttendance()) incomplete++;
            if (p.getStatus() == PayrollStatus.DRAFT) drafts++;
            else if (p.getStatus() == PayrollStatus.APPROVED) approved++;
            else if (p.getStatus() == PayrollStatus.PAID) paid++;
        }

        s.setTotalWorkingDays(workingDays.setScale(2, RoundingMode.HALF_UP));
        s.setTotalOvertime(totalOt);
        s.setTotalSalaryPayable(totalPayable.setScale(2, RoundingMode.HALF_UP));
        s.setTotalSalaryPaid(totalPaid.setScale(2, RoundingMode.HALF_UP));
        s.setPendingSalaryAmount(pending.setScale(2, RoundingMode.HALF_UP));
        s.setIncompleteAttendanceCount(incomplete);
        s.setDraftCount(drafts);
        s.setApprovedCount(approved);
        s.setPaidCount(paid);
        return s;
    }

    private PayrollResponse toResponse(Payroll p, boolean includeBreakdown) {
        PayrollResponse dto = new PayrollResponse();
        dto.setId(p.getId());
        dto.setGuardId(p.getGuard().getId());
        dto.setPayrollYear(p.getPayrollYear());
        dto.setPayrollMonth(p.getPayrollMonth());
        dto.setMonthName(formatMonthName(YearMonth.of(p.getPayrollYear(), p.getPayrollMonth())));
        dto.setStatus(p.getStatus());

        dto.setEmployeeId(p.getEmployeeIdSnapshot());
        dto.setGuardName(p.getGuardNameSnapshot());
        dto.setDeploymentSite(p.getDeploymentSiteSnapshot());
        dto.setDesignation(p.getDesignationSnapshot());
        dto.setSupervisorId(p.getSupervisorIdSnapshot());
        dto.setSupervisorName(p.getSupervisorNameSnapshot());
        dto.setJoiningDate(p.getJoiningDateSnapshot());

        dto.setMonthlySalary(p.getMonthlySalary());
        dto.setPerDaySalary(p.getPerDaySalary());
        dto.setSalaryDivisor(p.getSalaryDivisor());
        dto.setLeavePayFactor(p.getLeavePayFactor());
        dto.setHalfDayPayFactor(p.getHalfDayPayFactor());
        dto.setPaidHolidayPayFactor(p.getPaidHolidayPayFactor());
        dto.setOvertimeDayMultiplier(p.getOvertimeDayMultiplier());

        dto.setExpectedDays(p.getExpectedDays());
        dto.setPresentDays(p.getPresentDays());
        dto.setAbsentDays(p.getAbsentDays());
        dto.setLeaveDays(p.getLeaveDays());
        dto.setHalfDayCount(p.getHalfDayCount());
        dto.setPaidHolidayDays(p.getPaidHolidayDays());
        dto.setTotalOt(p.getTotalOt());
        dto.setMissingAttendanceDays(p.getMissingAttendanceDays());
        dto.setIncompleteAttendance(p.isIncompleteAttendance());
        dto.setPayableAttendanceDays(p.getPayableAttendanceDays());
        dto.setTotalPayableDays(p.getTotalPayableDays());

        dto.setWorkingSalary(p.getWorkingSalary());
        dto.setOtAmount(p.getOtAmount());
        dto.setTotalEarnedSalary(p.getTotalEarnedSalary());

        dto.setReviewNotes(p.getReviewNotes());
        dto.setCalculatedAt(p.getCalculatedAt());
        dto.setApprovedAt(p.getApprovedAt());
        dto.setApprovedByAdminName(p.getApprovedByAdmin() != null ? p.getApprovedByAdmin().getFullName() : null);
        dto.setPaymentDate(p.getPaymentDate());
        dto.setPaymentMethod(p.getPaymentMethod());
        dto.setPaymentReferenceNumber(p.getPaymentReferenceNumber());
        dto.setPaymentNotes(p.getPaymentNotes());
        dto.setPaidAt(p.getPaidAt());
        dto.setPaidByAdminName(p.getPaidByAdmin() != null ? p.getPaidByAdmin().getFullName() : null);

        if (includeBreakdown) {
            dto.setDailyBreakdown(deserializeBreakdown(p.getAttendanceBreakdownJson()));
        }
        return dto;
    }

    private String serializeBreakdown(List<PayrollDailyBreakdownItem> items) {
        try {
            return objectMapper.writeValueAsString(items);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize payroll attendance snapshot", ex);
        }
    }

    private List<PayrollDailyBreakdownItem> deserializeBreakdown(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private PayrollPolicy getOrCreatePolicyEntity() {
        return policyRepository.findTopByOrderByIdAsc()
                .orElseGet(() -> policyRepository.saveAndFlush(new PayrollPolicy()));
    }

    private User loadAdmin(Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found with id: " + adminId));
        if (admin.getRole() != Role.ADMIN) {
            throw new BadRequestException("Only administrators can execute payroll actions");
        }
        return admin;
    }

    private YearMonth resolveYearMonth(Integer year, Integer month) {
        if (month == null || month < 1 || month > 12) {
            throw new BadRequestException("Month must be between 1 and 12");
        }
        if (year == null || year < 2000 || year > 2100) {
            throw new BadRequestException("Year must be between 2000 and 2100");
        }
        return YearMonth.of(year, month);
    }

    private LocalDateTime nowIst() {
        return LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE));
    }

    private String formatMonthName(YearMonth period) {
        return period.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + period.getYear();
    }
}
