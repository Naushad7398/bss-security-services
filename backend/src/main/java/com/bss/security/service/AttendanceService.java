package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.MarkAttendanceRequest;
import com.bss.security.dto.request.UpdateAttendanceRequest;
import com.bss.security.dto.response.*;
import com.bss.security.entity.*;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.exception.ResourceNotFoundException;
import com.bss.security.repository.AttendanceRepository;
import com.bss.security.repository.SecurityGuardRepository;
import com.bss.security.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final SecurityGuardRepository guardRepository;
    private final UserRepository userRepository;
    private final Clock attendanceClock;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             SecurityGuardRepository guardRepository,
                             UserRepository userRepository,
                             Clock attendanceClock) {
        this.attendanceRepository = attendanceRepository;
        this.guardRepository = guardRepository;
        this.userRepository = userRepository;
        this.attendanceClock = attendanceClock;
    }

    public LocalDate getCurrentIstDate() {
        return LocalDate.now(attendanceClock.withZone(TimeConfig.IST_ZONE));
    }

    @Transactional
    public AttendanceResponse markAttendance(Long supervisorId, MarkAttendanceRequest request) {
        LocalDate todayIst = getCurrentIstDate();
        LocalDate targetDate = request.getAttendanceDate() != null ? request.getAttendanceDate() : todayIst;
        validateWritableIstDate(targetDate, todayIst);

        User supervisor = loadActiveSupervisor(supervisorId);
        SecurityGuard guard = guardRepository.findById(request.getGuardId())
                .orElseThrow(() -> new ResourceNotFoundException("Security guard not found with id: " + request.getGuardId()));

        verifySupervisorOwnsGuard(supervisorId, guard);

        if (!guard.isActive()) {
            throw new BadRequestException("Cannot mark attendance for an inactive security guard");
        }

        if (guard.getJoiningDate() != null && todayIst.isBefore(guard.getJoiningDate())) {
            throw new BadRequestException(
                    "Guard is not eligible for attendance before joining date (" + guard.getJoiningDate() + ")");
        }

        if (attendanceRepository.existsByGuardIdAndAttendanceDate(guard.getId(), todayIst)) {
            throw new DuplicateResourceException(
                    "Attendance has already been marked for guard " + guard.getEmployeeId() + " on " + todayIst);
        }

        int overtimeCount = resolveAndValidateOvertimeCount(
                request.getStatus(), request.getOvertimeCount(), request.getOvertime());

        Attendance attendance = new Attendance(
                guard,
                supervisor,
                todayIst,
                request.getStatus(),
                overtimeCount,
                normalizeRemarks(request.getRemarks())
        );

        Attendance saved = attendanceRepository.saveAndFlush(attendance);
        return AttendanceResponse.fromEntity(saved, todayIst);
    }

    @Transactional
    public AttendanceResponse updateAttendance(Long supervisorId, Long attendanceId, UpdateAttendanceRequest request) {
        LocalDate todayIst = getCurrentIstDate();
        if (request.getAttendanceDate() != null) {
            validateWritableIstDate(request.getAttendanceDate(), todayIst);
        }

        User supervisor = loadActiveSupervisor(supervisorId);
        Attendance attendance = attendanceRepository.findByIdWithDetails(attendanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with id: " + attendanceId));

        SecurityGuard guard = attendance.getGuard();
        verifySupervisorOwnsGuard(supervisorId, guard);

        if (!attendance.getAttendanceDate().equals(todayIst)) {
            throw new BadRequestException(
                    "Attendance record for " + attendance.getAttendanceDate()
                            + " is locked after midnight IST and cannot be edited.");
        }

        if (!guard.isActive()) {
            throw new BadRequestException("Cannot modify attendance for an inactive security guard");
        }

        int overtimeCount = resolveAndValidateOvertimeCount(
                request.getStatus(), request.getOvertimeCount(), request.getOvertime());

        attendance.setStatus(request.getStatus());
        attendance.setOvertimeCount(overtimeCount);
        attendance.setRemarks(normalizeRemarks(request.getRemarks()));
        attendance.setSupervisor(supervisor);

        Attendance updated = attendanceRepository.saveAndFlush(attendance);
        return AttendanceResponse.fromEntity(updated, todayIst);
    }

    @Transactional
    public void deleteAttendance(Long supervisorId, Long attendanceId) {
        LocalDate todayIst = getCurrentIstDate();
        Attendance attendance = attendanceRepository.findByIdWithDetails(attendanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with id: " + attendanceId));

        verifySupervisorOwnsGuard(supervisorId, attendance.getGuard());

        if (!attendance.getAttendanceDate().equals(todayIst)) {
            throw new BadRequestException(
                    "Attendance record for " + attendance.getAttendanceDate()
                            + " is locked after midnight IST and cannot be deleted.");
        }
        throw new BadRequestException("Attendance records cannot be deleted once submitted; update today's record instead.");
    }

    @Transactional(readOnly = true)
    public SupervisorDashboardResponse getSupervisorDashboard(Long supervisorId) {
        LocalDate todayIst = getCurrentIstDate();
        List<SecurityGuard> assignedGuards = guardRepository.findBySupervisorIdWithSupervisor(supervisorId);
        List<Attendance> todayAttendances = attendanceRepository.findBySupervisorScopeAndDate(supervisorId, todayIst);

        DailyAttendanceReportResponse dailyReport = buildDailyReport(
                assignedGuards,
                todayAttendances,
                todayIst,
                todayIst,
                null,
                null,
                null,
                null
        );

        long inactiveCount = assignedGuards.stream().filter(g -> !g.isActive()).count();
        DailyAttendanceSummaryResponse summary = dailyReport.getSummary();

        SupervisorDashboardResponse dashboard = new SupervisorDashboardResponse();
        dashboard.setIstDate(todayIst);
        dashboard.setTotalAssignedGuards(summary.getTotalGuards());
        dashboard.setInactiveAssignedGuards(inactiveCount);
        dashboard.setPresentCount(summary.getPresentCount());
        dashboard.setAbsentCount(summary.getAbsentCount());
        dashboard.setLeaveCount(summary.getLeaveCount());
        dashboard.setHalfDayCount(summary.getHalfDayCount());
        dashboard.setPendingCount(summary.getPendingCount());
        dashboard.setMarkedCount(summary.getMarkedCount());
        dashboard.setTodayOvertimeCount(summary.getTotalOvertimeCount());
        dashboard.setTodayRoster(dailyReport.getRecords());
        return dashboard;
    }

    @Transactional(readOnly = true)
    public DailyAttendanceReportResponse getSupervisorDailyAttendance(
            Long supervisorId, LocalDate date, String search, String site, String status) {
        LocalDate todayIst = getCurrentIstDate();
        LocalDate targetDate = date != null ? date : todayIst;

        List<SecurityGuard> assignedGuards = guardRepository.findBySupervisorIdWithSupervisor(supervisorId);
        List<Attendance> attendances = attendanceRepository.findBySupervisorScopeAndDate(supervisorId, targetDate);

        return buildDailyReport(assignedGuards, attendances, targetDate, todayIst, search, null, site, status);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getSupervisorAttendanceHistory(
            Long supervisorId, LocalDate startDate, LocalDate endDate,
            Long guardId, AttendanceStatus status, String search, String site) {
        LocalDate todayIst = getCurrentIstDate();

        if (guardId != null) {
            SecurityGuard guard = guardRepository.findById(guardId)
                    .orElseThrow(() -> new ResourceNotFoundException("Security guard not found with id: " + guardId));
            verifySupervisorOwnsGuard(supervisorId, guard);
        }

        List<Attendance> records;
        if (startDate != null && endDate != null) {
            if (startDate.isAfter(endDate)) {
                throw new BadRequestException("Start date cannot be after end date");
            }
            records = attendanceRepository.findBySupervisorScopeAndDateBetween(supervisorId, startDate, endDate);
        } else {
            records = attendanceRepository.findAllBySupervisorScope(supervisorId);
        }

        return filterAttendanceRecords(records, startDate, endDate, guardId, status, search, site, todayIst);
    }

    @Transactional(readOnly = true)
    public MonthlyAttendanceReportResponse getSupervisorMonthlyReport(
            Long supervisorId, Integer year, Integer month, String site, String search) {
        LocalDate todayIst = getCurrentIstDate();
        YearMonth targetMonth = resolveYearMonth(year, month, todayIst);

        List<SecurityGuard> assignedGuards = guardRepository.findBySupervisorIdWithSupervisor(supervisorId);
        List<Attendance> records = attendanceRepository.findBySupervisorScopeAndDateBetween(
                supervisorId, targetMonth.atDay(1), targetMonth.atEndOfMonth());

        return buildMonthlyReport(targetMonth, assignedGuards, records, todayIst, search, null, site);
    }

    @Transactional(readOnly = true)
    public DailyAttendanceReportResponse getAdminDailyReport(
            LocalDate date, Long supervisorId, String site, String status, String search) {
        LocalDate todayIst = getCurrentIstDate();
        LocalDate targetDate = date != null ? date : todayIst;

        List<SecurityGuard> allGuards = guardRepository.findAllWithSupervisorOrderByCreatedAtDesc();
        List<Attendance> attendances = attendanceRepository.findByAttendanceDateWithDetails(targetDate);

        return buildDailyReport(allGuards, attendances, targetDate, todayIst, search, supervisorId, site, status);
    }

    @Transactional(readOnly = true)
    public MonthlyAttendanceReportResponse getAdminMonthlyReport(
            Integer year, Integer month, Long supervisorId, String site, String search) {
        LocalDate todayIst = getCurrentIstDate();
        YearMonth targetMonth = resolveYearMonth(year, month, todayIst);

        List<SecurityGuard> allGuards = guardRepository.findAllWithSupervisorOrderByCreatedAtDesc();
        List<Attendance> records = attendanceRepository.findByAttendanceDateBetweenWithDetails(
                targetMonth.atDay(1), targetMonth.atEndOfMonth());

        return buildMonthlyReport(targetMonth, allGuards, records, todayIst, search, supervisorId, site);
    }

    private void validateWritableIstDate(LocalDate targetDate, LocalDate todayIst) {
        if (targetDate.isBefore(todayIst)) {
            throw new BadRequestException(
                    "Attendance for past date (" + targetDate + ") is locked after midnight IST and cannot be created or modified.");
        }
        if (targetDate.isAfter(todayIst)) {
            throw new BadRequestException(
                    "Future-date attendance (" + targetDate + ") is not permitted. Only today's IST date (" + todayIst + ") is allowed.");
        }
    }

    private User loadActiveSupervisor(Long supervisorId) {
        User supervisor = userRepository.findById(supervisorId)
                .orElseThrow(() -> new ResourceNotFoundException("Supervisor not found with id: " + supervisorId));
        if (supervisor.getRole() != Role.SUPERVISOR) {
            throw new AccessDeniedException("Only supervisors can perform attendance operations");
        }
        if (!supervisor.isEnabled()) {
            throw new AccessDeniedException("Supervisor account is disabled");
        }
        return supervisor;
    }

    private void verifySupervisorOwnsGuard(Long supervisorId, SecurityGuard guard) {
        if (guard.getSupervisor() == null || !guard.getSupervisor().getId().equals(supervisorId)) {
            throw new AccessDeniedException("Access denied: you cannot access or modify attendance for another supervisor's guard");
        }
    }

    private String normalizeRemarks(String remarks) {
        if (!StringUtils.hasText(remarks)) {
            return null;
        }
        return remarks.trim();
    }

    private int resolveAndValidateOvertimeCount(
            AttendanceStatus status, BigDecimal overtimeCountInput, Boolean overtimeFlag) {
        int resolved = 0;
        if (overtimeCountInput != null) {
            if (overtimeCountInput.compareTo(BigDecimal.ZERO) == 0) {
                resolved = 0;
            } else if (overtimeCountInput.compareTo(BigDecimal.ONE) == 0) {
                resolved = 1;
            } else if (overtimeCountInput.compareTo(BigDecimal.ZERO) > 0
                    && overtimeCountInput.compareTo(BigDecimal.ONE) < 0) {
                throw new BadRequestException(
                        "Half OT is not allowed. Only No OT (0) or Full OT (1) is permitted.");
            } else {
                throw new BadRequestException(
                        "Maximum one OT per employee per day is allowed (0 or 1).");
            }
            if (overtimeFlag != null && ((resolved == 1) != overtimeFlag)) {
                throw new BadRequestException("Conflicting overtime flags submitted.");
            }
        } else if (overtimeFlag != null) {
            resolved = overtimeFlag ? 1 : 0;
        }

        if (resolved == 1 && status != AttendanceStatus.PRESENT) {
            throw new BadRequestException(
                    "Overtime (OT) is allowed only when attendance status is PRESENT.");
        }
        return resolved;
    }

    private YearMonth resolveYearMonth(Integer year, Integer month, LocalDate todayIst) {
        int resolvedYear = year != null ? year : todayIst.getYear();
        int resolvedMonth = month != null ? month : todayIst.getMonthValue();
        if (resolvedMonth < 1 || resolvedMonth > 12) {
            throw new BadRequestException("Month must be between 1 and 12");
        }
        if (resolvedYear < 2000 || resolvedYear > 2100) {
            throw new BadRequestException("Year must be between 2000 and 2100");
        }
        return YearMonth.of(resolvedYear, resolvedMonth);
    }

    private DailyAttendanceReportResponse buildDailyReport(
            List<SecurityGuard> guards,
            List<Attendance> attendances,
            LocalDate targetDate,
            LocalDate todayIst,
            String search,
            Long supervisorId,
            String site,
            String statusFilter) {

        boolean isDateLocked = !targetDate.equals(todayIst);
        Map<Long, Attendance> attendanceByGuardId = attendances.stream()
                .collect(Collectors.toMap(a -> a.getGuard().getId(), Function.identity(), (a, b) -> a));

        List<SecurityGuard> matchingGuards = filterGuards(guards, search, supervisorId, site).stream()
                .filter(g -> {
                    boolean hasRecord = attendanceByGuardId.containsKey(g.getId());
                    if (hasRecord) {
                        return true;
                    }
                    if (!g.isActive()) {
                        return false;
                    }
                    if (targetDate.isAfter(todayIst)) {
                        return false;
                    }
                    return g.getJoiningDate() == null
                            || !g.getJoiningDate().isAfter(targetDate);
                })
                .sorted(Comparator.comparing(SecurityGuard::getFullName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(SecurityGuard::getId))
                .collect(Collectors.toList());

        long present = 0;
        long absent = 0;
        long leave = 0;
        long halfDay = 0;
        long pending = 0;
        long totalOvertime = 0;

        List<GuardDailyAttendanceItemResponse> allItems = new ArrayList<>();
        for (SecurityGuard guard : matchingGuards) {
            Attendance record = attendanceByGuardId.get(guard.getId());
            GuardDailyAttendanceItemResponse item = new GuardDailyAttendanceItemResponse();
            item.setGuardId(guard.getId());
            item.setEmployeeId(guard.getEmployeeId());
            item.setFullName(guard.getFullName());
            item.setPhone(guard.getPhone());
            item.setDeploymentSite(guard.getDeploymentSite());
            item.setJoiningDate(guard.getJoiningDate());
            item.setActive(guard.isActive());
            item.setSupervisorId(guard.getSupervisor() != null ? guard.getSupervisor().getId() : null);
            item.setSupervisorName(guard.getSupervisor() != null ? guard.getSupervisor().getFullName() : null);
            item.setAttendanceDate(targetDate);
            item.setLocked(isDateLocked);

            if (record != null) {
                item.setAttendanceId(record.getId());
                item.setStatus(record.getStatus());
                item.setOvertimeCount(record.getOvertimeCount());
                item.setRemarks(record.getRemarks());
                item.setPending(false);
                item.setCreatedAt(record.getCreatedAt());
                item.setUpdatedAt(record.getUpdatedAt());
                totalOvertime += record.getOvertimeCount();

                switch (record.getStatus()) {
                    case PRESENT -> present++;
                    case ABSENT -> absent++;
                    case LEAVE -> leave++;
                    case HALF_DAY -> halfDay++;
                }
            } else {
                item.setAttendanceId(null);
                item.setStatus(null);
                item.setOvertimeCount(0);
                item.setRemarks(null);
                item.setPending(true);
                pending++;
            }

            allItems.add(item);
        }

        long totalGuards = allItems.size();
        long markedCount = present + absent + leave + halfDay;

        List<GuardDailyAttendanceItemResponse> filteredItems = allItems;
        if (StringUtils.hasText(statusFilter) && !"ALL".equalsIgnoreCase(statusFilter.trim())) {
            String normalizedStatus = statusFilter.trim().toUpperCase();
            if ("PENDING".equals(normalizedStatus)) {
                filteredItems = allItems.stream().filter(GuardDailyAttendanceItemResponse::isPending).collect(Collectors.toList());
            } else {
                AttendanceStatus targetStatus = parseAttendanceStatus(normalizedStatus);
                filteredItems = allItems.stream()
                        .filter(i -> i.getStatus() == targetStatus)
                        .collect(Collectors.toList());
            }
        }

        DailyAttendanceSummaryResponse summary = new DailyAttendanceSummaryResponse(
                totalGuards, present, absent, leave, halfDay, pending, markedCount, totalOvertime);

        return new DailyAttendanceReportResponse(targetDate, todayIst, isDateLocked, summary, filteredItems);
    }

    private MonthlyAttendanceReportResponse buildMonthlyReport(
            YearMonth targetMonth,
            List<SecurityGuard> guards,
            List<Attendance> records,
            LocalDate todayIst,
            String search,
            Long supervisorId,
            String site) {

        List<SecurityGuard> matchingGuards = filterGuards(guards, search, supervisorId, site);
        Set<Long> matchingGuardIds = matchingGuards.stream().map(SecurityGuard::getId).collect(Collectors.toSet());

        List<Attendance> filteredRecords = records.stream()
                .filter(r -> matchingGuardIds.contains(r.getGuard().getId()))
                .collect(Collectors.toList());

        Map<Long, List<Attendance>> recordsByGuard = filteredRecords.stream()
                .collect(Collectors.groupingBy(r -> r.getGuard().getId()));

        List<GuardMonthlySummaryResponse> guardSummaries = new ArrayList<>();
        long totalPresent = 0;
        long totalAbsent = 0;
        long totalLeave = 0;
        long totalHalfDay = 0;
        long totalOvertime = 0;

        List<SecurityGuard> sortedGuards = matchingGuards.stream()
                .filter(g -> g.isActive() || recordsByGuard.containsKey(g.getId()))
                .sorted(Comparator.comparing(SecurityGuard::getFullName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(SecurityGuard::getId))
                .collect(Collectors.toList());

        for (SecurityGuard guard : sortedGuards) {
            List<Attendance> guardRecords = recordsByGuard.getOrDefault(guard.getId(), List.of());
            long present = guardRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
            long absent = guardRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
            long leave = guardRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.LEAVE).count();
            long halfDay = guardRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.HALF_DAY).count();
            long guardOt = guardRecords.stream().mapToLong(Attendance::getOvertimeCount).sum();
            long marked = guardRecords.size();

            double percentage = marked > 0
                    ? Math.round(((present + (halfDay * 0.5)) / marked) * 1000.0) / 10.0
                    : 0.0;

            GuardMonthlySummaryResponse gs = new GuardMonthlySummaryResponse();
            gs.setGuardId(guard.getId());
            gs.setEmployeeId(guard.getEmployeeId());
            gs.setFullName(guard.getFullName());
            gs.setPhone(guard.getPhone());
            gs.setDeploymentSite(guard.getDeploymentSite());
            gs.setSupervisorId(guard.getSupervisor() != null ? guard.getSupervisor().getId() : null);
            gs.setSupervisorName(guard.getSupervisor() != null ? guard.getSupervisor().getFullName() : null);
            gs.setActive(guard.isActive());
            gs.setPresentDays(present);
            gs.setAbsentDays(absent);
            gs.setLeaveDays(leave);
            gs.setHalfDays(halfDay);
            gs.setTotalOvertimeDays(guardOt);
            gs.setTotalMarkedDays(marked);
            gs.setAttendancePercentage(percentage);
            guardSummaries.add(gs);

            totalPresent += present;
            totalAbsent += absent;
            totalLeave += leave;
            totalHalfDay += halfDay;
            totalOvertime += guardOt;
        }

        long totalRecords = filteredRecords.size();
        double overallRate = totalRecords > 0
                ? Math.round(((totalPresent + (totalHalfDay * 0.5)) / totalRecords) * 1000.0) / 10.0
                : 0.0;

        MonthlyAttendanceSummaryResponse summary = new MonthlyAttendanceSummaryResponse(
                sortedGuards.size(), totalRecords, totalPresent, totalAbsent, totalLeave, totalHalfDay, totalOvertime, overallRate);

        List<AttendanceResponse> recordDtos = filteredRecords.stream()
                .map(r -> AttendanceResponse.fromEntity(r, todayIst))
                .collect(Collectors.toList());

        String monthName = targetMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + targetMonth.getYear();

        return new MonthlyAttendanceReportResponse(
                targetMonth.getYear(),
                targetMonth.getMonthValue(),
                monthName,
                todayIst,
                summary,
                guardSummaries,
                recordDtos
        );
    }

    private List<AttendanceResponse> filterAttendanceRecords(
            List<Attendance> records,
            LocalDate startDate,
            LocalDate endDate,
            Long guardId,
            AttendanceStatus status,
            String search,
            String site,
            LocalDate todayIst) {

        String normalizedSearch = StringUtils.hasText(search) ? search.trim().toLowerCase() : null;
        String normalizedSite = StringUtils.hasText(site) ? site.trim().toLowerCase() : null;

        return records.stream()
                .filter(r -> startDate == null || !r.getAttendanceDate().isBefore(startDate))
                .filter(r -> endDate == null || !r.getAttendanceDate().isAfter(endDate))
                .filter(r -> guardId == null || r.getGuard().getId().equals(guardId))
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> normalizedSite == null
                        || (r.getGuard().getDeploymentSite() != null
                            && r.getGuard().getDeploymentSite().toLowerCase().contains(normalizedSite)))
                .filter(r -> normalizedSearch == null
                        || (r.getGuard().getFullName() != null && r.getGuard().getFullName().toLowerCase().contains(normalizedSearch))
                        || (r.getGuard().getEmployeeId() != null && r.getGuard().getEmployeeId().toLowerCase().contains(normalizedSearch))
                        || (r.getGuard().getDeploymentSite() != null && r.getGuard().getDeploymentSite().toLowerCase().contains(normalizedSearch))
                        || (r.getRemarks() != null && r.getRemarks().toLowerCase().contains(normalizedSearch)))
                .map(r -> AttendanceResponse.fromEntity(r, todayIst))
                .collect(Collectors.toList());
    }

    private List<SecurityGuard> filterGuards(
            List<SecurityGuard> guards, String search, Long supervisorId, String site) {
        return guards.stream()
                .filter(g -> SecurityGuardService.matchesFilters(g, search, supervisorId, site))
                .collect(Collectors.toList());
    }

    private AttendanceStatus parseAttendanceStatus(String value) {
        try {
            return AttendanceStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid attendance status filter: " + value);
        }
    }
}
