package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.SaveEmployeeSalaryRequest;
import com.bss.security.dto.response.EmployeeSalaryResponse;
import com.bss.security.dto.response.GuardSalaryOverviewResponse;
import com.bss.security.entity.*;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.ResourceNotFoundException;
import com.bss.security.repository.EmployeeSalaryRepository;
import com.bss.security.repository.PayrollRepository;
import com.bss.security.repository.SecurityGuardRepository;
import com.bss.security.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EmployeeSalaryService {

    private static final BigDecimal THIRTY = BigDecimal.valueOf(30);

    private final EmployeeSalaryRepository salaryRepository;
    private final SecurityGuardRepository guardRepository;
    private final PayrollRepository payrollRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public EmployeeSalaryService(EmployeeSalaryRepository salaryRepository,
                                 SecurityGuardRepository guardRepository,
                                 PayrollRepository payrollRepository,
                                 UserRepository userRepository,
                                 Clock attendanceClock) {
        this.salaryRepository = salaryRepository;
        this.guardRepository = guardRepository;
        this.payrollRepository = payrollRepository;
        this.userRepository = userRepository;
        this.clock = attendanceClock;
    }

    @Transactional(readOnly = true)
    public List<GuardSalaryOverviewResponse> getAllGuardSalaryOverviews(
            String search, Long supervisorId, String site, Boolean active) {

        LocalDate todayIst = LocalDate.now(clock.withZone(TimeConfig.IST_ZONE));
        List<SecurityGuard> guards = guardRepository.findAllWithSupervisorOrderByCreatedAtDesc();
        List<EmployeeSalary> allSalaries = salaryRepository.findAllWithGuardOrderByEffectiveFromDesc();

        Map<Long, List<EmployeeSalary>> salariesByGuard = allSalaries.stream()
                .collect(Collectors.groupingBy(s -> s.getGuard().getId()));

        return guards.stream()
                .filter(g -> active == null || g.isActive() == active)
                .filter(g -> SecurityGuardService.matchesFilters(g, search, supervisorId, site))
                .map(g -> buildGuardOverview(g, salariesByGuard.getOrDefault(g.getId(), List.of()), todayIst))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EmployeeSalaryResponse> getGuardSalaryHistory(Long guardId) {
        if (!guardRepository.existsById(guardId)) {
            throw new ResourceNotFoundException("Security guard not found with id: " + guardId);
        }
        return salaryRepository.findHistoryByGuardIdWithDetails(guardId).stream()
                .map(EmployeeSalaryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public EmployeeSalaryResponse saveOrUpdateGuardSalary(Long adminUserId, SaveEmployeeSalaryRequest request) {
        SecurityGuard guard = guardRepository.findById(request.getGuardId())
                .orElseThrow(() -> new ResourceNotFoundException("Security guard not found with id: " + request.getGuardId()));

        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found with id: " + adminUserId));

        BigDecimal normalizedSalary = request.getMonthlySalary().setScale(2, RoundingMode.HALF_UP);
        if (normalizedSalary.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Monthly salary must be greater than zero");
        }

        LocalDate effectiveFrom = request.getEffectiveFrom();
        int effectiveYm = effectiveFrom.getYear() * 12 + effectiveFrom.getMonthValue();

        // Protect already approved/paid payroll periods from retroactive salary alterations
        if (payrollRepository.existsLockedPayrollFromPeriod(
                guard.getId(), List.of(PayrollStatus.APPROVED, PayrollStatus.PAID), effectiveYm)) {
            throw new BadRequestException(
                    "An APPROVED or PAID payroll already exists from " + effectiveFrom.getMonth()
                            + " " + effectiveFrom.getYear()
                            + " onward for this guard. Use a later effective date so historical payroll records remain preserved.");
        }

        EmployeeSalary entry = salaryRepository.findByGuardIdAndEffectiveFrom(guard.getId(), effectiveFrom)
                .orElseGet(EmployeeSalary::new);

        entry.setGuard(guard);
        entry.setMonthlySalary(normalizedSalary);
        entry.setEffectiveFrom(effectiveFrom);
        entry.setNotes(StringUtils.hasText(request.getNotes()) ? request.getNotes().trim() : null);
        entry.setCreatedByAdmin(admin);

        EmployeeSalary saved = salaryRepository.saveAndFlush(entry);
        rebalanceEffectiveRanges(guard.getId());

        EmployeeSalary refreshed = salaryRepository.findById(saved.getId()).orElse(saved);
        return EmployeeSalaryResponse.fromEntity(refreshed);
    }

    @Transactional(readOnly = true)
    public Optional<EmployeeSalary> resolveSalaryForPeriod(Long guardId, LocalDate periodStart, LocalDate periodEnd) {
        List<EmployeeSalary> candidates = salaryRepository.findApplicableSalariesForPeriod(guardId, periodStart, periodEnd);
        if (!candidates.isEmpty()) {
            return Optional.of(candidates.get(0));
        }
        List<EmployeeSalary> fallback = salaryRepository.findLatestEffectiveUpToDate(guardId, periodEnd);
        return fallback.isEmpty() ? Optional.empty() : Optional.of(fallback.get(0));
    }

    private void rebalanceEffectiveRanges(Long guardId) {
        List<EmployeeSalary> orderedAsc = salaryRepository.findByGuardIdOrderByEffectiveFromDescIdDesc(guardId)
                .stream()
                .sorted(Comparator.comparing(EmployeeSalary::getEffectiveFrom).thenComparing(EmployeeSalary::getId))
                .collect(Collectors.toList());

        for (int i = 0; i < orderedAsc.size(); i++) {
            EmployeeSalary curr = orderedAsc.get(i);
            if (i + 1 < orderedAsc.size()) {
                LocalDate nextStart = orderedAsc.get(i + 1).getEffectiveFrom();
                curr.setEffectiveTo(nextStart.minusDays(1));
            } else {
                curr.setEffectiveTo(null);
            }
        }
        salaryRepository.saveAll(orderedAsc);
    }

    private GuardSalaryOverviewResponse buildGuardOverview(
            SecurityGuard guard, List<EmployeeSalary> historyEntities, LocalDate todayIst) {
        GuardSalaryOverviewResponse dto = new GuardSalaryOverviewResponse();
        dto.setGuardId(guard.getId());
        dto.setEmployeeId(guard.getEmployeeId());
        dto.setFullName(guard.getFullName());
        dto.setDeploymentSite(guard.getDeploymentSite());
        dto.setDesignation(guard.getDesignation());
        dto.setSupervisorId(guard.getSupervisor() != null ? guard.getSupervisor().getId() : null);
        dto.setSupervisorName(guard.getSupervisor() != null ? guard.getSupervisor().getFullName() : null);
        dto.setJoiningDate(guard.getJoiningDate());
        dto.setActive(guard.isActive());

        List<EmployeeSalary> sortedDesc = historyEntities.stream()
                .sorted(Comparator.comparing(EmployeeSalary::getEffectiveFrom).reversed()
                        .thenComparing(EmployeeSalary::getId, Comparator.reverseOrder()))
                .collect(Collectors.toList());

        EmployeeSalary activeNow = sortedDesc.stream()
                .filter(s -> !s.getEffectiveFrom().isAfter(todayIst))
                .findFirst()
                .orElse(sortedDesc.isEmpty() ? null : sortedDesc.get(0));

        if (activeNow != null) {
            dto.setCurrentSalaryId(activeNow.getId());
            dto.setCurrentMonthlySalary(activeNow.getMonthlySalary());
            dto.setPerDaySalary(activeNow.getMonthlySalary().divide(THIRTY, 2, RoundingMode.HALF_UP));
            dto.setEffectiveFrom(activeNow.getEffectiveFrom());
        }

        dto.setHistoryCount(sortedDesc.size());
        dto.setHistory(sortedDesc.stream().map(EmployeeSalaryResponse::fromEntity).collect(Collectors.toList()));
        return dto;
    }
}
