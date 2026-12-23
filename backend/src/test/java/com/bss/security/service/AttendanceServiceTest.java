package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.MarkAttendanceRequest;
import com.bss.security.dto.request.UpdateAttendanceRequest;
import com.bss.security.dto.response.AttendanceResponse;
import com.bss.security.dto.response.DailyAttendanceReportResponse;
import com.bss.security.entity.*;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.repository.AttendanceRepository;
import com.bss.security.repository.SecurityGuardRepository;
import com.bss.security.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private SecurityGuardRepository guardRepository;

    @Mock
    private UserRepository userRepository;

    // 2026-12-24 00:05:00 IST (still 2026-12-23 18:35:00 UTC) - verifies Asia/Kolkata boundary
    private static final Instant IST_JUST_AFTER_MIDNIGHT =
            ZonedDateTime.of(2026, 12, 24, 0, 5, 0, 0, TimeConfig.IST_ZONE).toInstant();

    private Clock fixedUtcClockWithIstDate;
    private AttendanceService attendanceService;

    private User supervisorA;
    private User supervisorB;
    private SecurityGuard guardAssignedToA;
    private SecurityGuard guardAssignedToB;
    private SecurityGuard inactiveGuardAssignedToA;

    @BeforeEach
    void setUp() {
        fixedUtcClockWithIstDate = Clock.fixed(IST_JUST_AFTER_MIDNIGHT, ZoneOffset.UTC);
        attendanceService = new AttendanceService(
                attendanceRepository,
                guardRepository,
                userRepository,
                fixedUtcClockWithIstDate
        );

        supervisorA = new User("Supervisor Alpha", "sup.a@bss.com", "9876543210", "hashed", Role.SUPERVISOR);
        supervisorA.setId(10L);

        supervisorB = new User("Supervisor Beta", "sup.b@bss.com", "9876543211", "hashed", Role.SUPERVISOR);
        supervisorB.setId(20L);

        guardAssignedToA = new SecurityGuard(
                "BSS-G-001", "Ramesh Yadav", "9000000001", "Tech Park Gate 1",
                supervisorA, LocalDate.of(2025, 1, 10), true);
        guardAssignedToA.setId(101L);

        guardAssignedToB = new SecurityGuard(
                "BSS-G-002", "Suresh Singh", "9000000002", "Corporate Tower B",
                supervisorB, LocalDate.of(2025, 2, 15), true);
        guardAssignedToB.setId(102L);

        inactiveGuardAssignedToA = new SecurityGuard(
                "BSS-G-003", "Inactive Guard", "9000000003", "Gate 3",
                supervisorA, LocalDate.of(2024, 6, 1), false);
        inactiveGuardAssignedToA.setId(103L);
    }

    @Test
    void currentIstDateUsesAsiaKolkataEvenAtEarlyIstMorning() {
        assertThat(attendanceService.getCurrentIstDate()).isEqualTo(LocalDate.of(2026, 12, 24));
    }

    @Test
    void markAttendanceSucceedsForCurrentIstDate() {
        MarkAttendanceRequest req = new MarkAttendanceRequest();
        req.setGuardId(101L);
        req.setAttendanceDate(LocalDate.of(2026, 12, 24));
        req.setStatus(AttendanceStatus.PRESENT);
        req.setRemarks("On time at Gate 1");

        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(guardRepository.findById(101L)).thenReturn(Optional.of(guardAssignedToA));
        when(attendanceRepository.existsByGuardIdAndAttendanceDate(101L, LocalDate.of(2026, 12, 24)))
                .thenReturn(false);
        when(attendanceRepository.saveAndFlush(any(Attendance.class))).thenAnswer(inv -> {
            Attendance saved = inv.getArgument(0);
            saved.setId(500L);
            return saved;
        });

        AttendanceResponse response = attendanceService.markAttendance(10L, req);

        assertThat(response.getId()).isEqualTo(500L);
        assertThat(response.getAttendanceDate()).isEqualTo(LocalDate.of(2026, 12, 24));
        assertThat(response.getStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(response.isLocked()).isFalse();
        assertThat(response.getRemarks()).isEqualTo("On time at Gate 1");
    }

    @Test
    void markAttendancePreventsDuplicateRecordForSameGuardAndDate() {
        MarkAttendanceRequest req = new MarkAttendanceRequest();
        req.setGuardId(101L);
        req.setStatus(AttendanceStatus.PRESENT);

        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(guardRepository.findById(101L)).thenReturn(Optional.of(guardAssignedToA));
        when(attendanceRepository.existsByGuardIdAndAttendanceDate(101L, LocalDate.of(2026, 12, 24)))
                .thenReturn(true);

        assertThatThrownBy(() -> attendanceService.markAttendance(10L, req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already been marked");

        verify(attendanceRepository, never()).saveAndFlush(any());
    }

    @Test
    void concurrentDuplicateInsertReliesOnDatabaseConstraint() {
        MarkAttendanceRequest req = new MarkAttendanceRequest();
        req.setGuardId(101L);
        req.setStatus(AttendanceStatus.PRESENT);

        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(guardRepository.findById(101L)).thenReturn(Optional.of(guardAssignedToA));
        when(attendanceRepository.existsByGuardIdAndAttendanceDate(101L, LocalDate.of(2026, 12, 24)))
                .thenReturn(false);
        when(attendanceRepository.saveAndFlush(any(Attendance.class)))
                .thenThrow(new DataIntegrityViolationException("uk_attendance_guard_date"));

        assertThatThrownBy(() -> attendanceService.markAttendance(10L, req))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void markAttendanceRejectsPreviousDateAfterMidnightIst() {
        MarkAttendanceRequest req = new MarkAttendanceRequest();
        req.setGuardId(101L);
        req.setAttendanceDate(LocalDate.of(2026, 12, 23)); // Yesterday in IST, even though UTC is 2026-12-23
        req.setStatus(AttendanceStatus.PRESENT);

        assertThatThrownBy(() -> attendanceService.markAttendance(10L, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("locked after midnight IST");
    }

    @Test
    void markAttendanceRejectsFutureDate() {
        MarkAttendanceRequest req = new MarkAttendanceRequest();
        req.setGuardId(101L);
        req.setAttendanceDate(LocalDate.of(2026, 12, 25));
        req.setStatus(AttendanceStatus.LEAVE);

        assertThatThrownBy(() -> attendanceService.markAttendance(10L, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Future-date attendance");
    }

    @Test
    void sameDayEditSucceedsForAssignedGuard() {
        Attendance existing = new Attendance(
                guardAssignedToA, supervisorA, LocalDate.of(2026, 12, 24),
                AttendanceStatus.PRESENT, "Morning shift");
        existing.setId(501L);

        UpdateAttendanceRequest req = new UpdateAttendanceRequest();
        req.setStatus(AttendanceStatus.HALF_DAY);
        req.setRemarks("Left early for medical emergency");

        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(attendanceRepository.findByIdWithDetails(501L)).thenReturn(Optional.of(existing));
        when(attendanceRepository.saveAndFlush(any(Attendance.class))).thenAnswer(inv -> inv.getArgument(0));

        AttendanceResponse updated = attendanceService.updateAttendance(10L, 501L, req);

        assertThat(updated.getStatus()).isEqualTo(AttendanceStatus.HALF_DAY);
        assertThat(updated.getRemarks()).isEqualTo("Left early for medical emergency");
        assertThat(updated.isLocked()).isFalse();
    }

    @Test
    void previousDayEditIsRejectedAfterMidnightIst() {
        Attendance historical = new Attendance(
                guardAssignedToA, supervisorA, LocalDate.of(2026, 12, 23),
                AttendanceStatus.PRESENT, "Yesterday");
        historical.setId(502L);

        UpdateAttendanceRequest req = new UpdateAttendanceRequest();
        req.setStatus(AttendanceStatus.ABSENT);

        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(attendanceRepository.findByIdWithDetails(502L)).thenReturn(Optional.of(historical));

        assertThatThrownBy(() -> attendanceService.updateAttendance(10L, 502L, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("locked after midnight IST");
    }

    @Test
    void deletePreviousDayAttendanceIsRejectedAfterMidnightIst() {
        Attendance historical = new Attendance(
                guardAssignedToA, supervisorA, LocalDate.of(2026, 12, 23),
                AttendanceStatus.PRESENT, "Yesterday");
        historical.setId(503L);

        when(attendanceRepository.findByIdWithDetails(503L)).thenReturn(Optional.of(historical));

        assertThatThrownBy(() -> attendanceService.deleteAttendance(10L, 503L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("locked after midnight IST");
    }

    @Test
    void supervisorCannotMarkOrUpdateAnotherSupervisorsGuardAttendance() {
        MarkAttendanceRequest markReq = new MarkAttendanceRequest();
        markReq.setGuardId(102L);
        markReq.setStatus(AttendanceStatus.PRESENT);

        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(guardRepository.findById(102L)).thenReturn(Optional.of(guardAssignedToB));

        assertThatThrownBy(() -> attendanceService.markAttendance(10L, markReq))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("another supervisor");

        Attendance bRecord = new Attendance(
                guardAssignedToB, supervisorB, LocalDate.of(2026, 12, 24),
                AttendanceStatus.PRESENT, null);
        bRecord.setId(504L);
        when(attendanceRepository.findByIdWithDetails(504L)).thenReturn(Optional.of(bRecord));

        UpdateAttendanceRequest updateReq = new UpdateAttendanceRequest();
        updateReq.setStatus(AttendanceStatus.ABSENT);

        assertThatThrownBy(() -> attendanceService.updateAttendance(10L, 504L, updateReq))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("another supervisor");
    }

    @Test
    void supervisorCannotQueryHistoryOfAnotherSupervisorsGuard() {
        when(guardRepository.findById(102L)).thenReturn(Optional.of(guardAssignedToB));

        assertThatThrownBy(() -> attendanceService.getSupervisorAttendanceHistory(
                10L, null, null, 102L, null, null, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void inactiveGuardCannotHaveNewAttendanceMarked() {
        MarkAttendanceRequest req = new MarkAttendanceRequest();
        req.setGuardId(103L);
        req.setStatus(AttendanceStatus.PRESENT);

        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(guardRepository.findById(103L)).thenReturn(Optional.of(inactiveGuardAssignedToA));

        assertThatThrownBy(() -> attendanceService.markAttendance(10L, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("inactive security guard");
    }

    @Test
    void dailyReportMarksHistoricalDatesLockedAndTodayUnlocked() {
        when(guardRepository.findAllWithSupervisorOrderByCreatedAtDesc()).thenReturn(List.of(guardAssignedToA));
        when(attendanceRepository.findByAttendanceDateWithDetails(LocalDate.of(2026, 12, 23)))
                .thenReturn(List.of());

        DailyAttendanceReportResponse pastReport = attendanceService.getAdminDailyReport(
                LocalDate.of(2026, 12, 23), null, null, null, null);
        assertThat(pastReport.isLocked()).isTrue();
        assertThat(pastReport.getSummary().getPendingCount()).isEqualTo(1L);

        when(attendanceRepository.findByAttendanceDateWithDetails(LocalDate.of(2026, 12, 24)))
                .thenReturn(List.of());
        DailyAttendanceReportResponse todayReport = attendanceService.getAdminDailyReport(
                LocalDate.of(2026, 12, 24), null, null, null, null);
        assertThat(todayReport.isLocked()).isFalse();
    }

    @Test
    void markAndSameDayUpdateWithFullOtSucceedsForPresentOnly() {
        MarkAttendanceRequest markReq = new MarkAttendanceRequest();
        markReq.setGuardId(101L);
        markReq.setAttendanceDate(LocalDate.of(2026, 12, 24));
        markReq.setStatus(AttendanceStatus.PRESENT);
        markReq.setOvertimeCount(BigDecimal.ONE);
        markReq.setRemarks("Full shift + OT");

        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(guardRepository.findById(101L)).thenReturn(Optional.of(guardAssignedToA));
        when(attendanceRepository.existsByGuardIdAndAttendanceDate(101L, LocalDate.of(2026, 12, 24)))
                .thenReturn(false);
        when(attendanceRepository.saveAndFlush(any(Attendance.class))).thenAnswer(inv -> {
            Attendance saved = inv.getArgument(0);
            saved.setId(510L);
            return saved;
        });

        AttendanceResponse created = attendanceService.markAttendance(10L, markReq);
        assertThat(created.getOvertimeCount()).isEqualTo(1);

        // Same-day update toggling OT back to 0 when switched to HALF_DAY
        Attendance entity = new Attendance(
                guardAssignedToA, supervisorA, LocalDate.of(2026, 12, 24),
                AttendanceStatus.PRESENT, 1, "Full shift + OT");
        entity.setId(510L);
        when(attendanceRepository.findByIdWithDetails(510L)).thenReturn(Optional.of(entity));

        UpdateAttendanceRequest updateReq = new UpdateAttendanceRequest();
        updateReq.setStatus(AttendanceStatus.HALF_DAY);
        updateReq.setOvertimeCount(BigDecimal.ZERO);

        AttendanceResponse updated = attendanceService.updateAttendance(10L, 510L, updateReq);
        assertThat(updated.getStatus()).isEqualTo(AttendanceStatus.HALF_DAY);
        assertThat(updated.getOvertimeCount()).isEqualTo(0);
    }

    @Test
    void halfOtAndMultipleOtAndNonPresentOtAreRejected() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(supervisorA));
        when(guardRepository.findById(101L)).thenReturn(Optional.of(guardAssignedToA));
        when(attendanceRepository.existsByGuardIdAndAttendanceDate(101L, LocalDate.of(2026, 12, 24)))
                .thenReturn(false);

        MarkAttendanceRequest halfOtReq = new MarkAttendanceRequest();
        halfOtReq.setGuardId(101L);
        halfOtReq.setStatus(AttendanceStatus.PRESENT);
        halfOtReq.setOvertimeCount(new BigDecimal("0.5"));

        assertThatThrownBy(() -> attendanceService.markAttendance(10L, halfOtReq))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Half OT");

        MarkAttendanceRequest doubleOtReq = new MarkAttendanceRequest();
        doubleOtReq.setGuardId(101L);
        doubleOtReq.setStatus(AttendanceStatus.PRESENT);
        doubleOtReq.setOvertimeCount(new BigDecimal("2"));

        assertThatThrownBy(() -> attendanceService.markAttendance(10L, doubleOtReq))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Maximum one OT");

        for (AttendanceStatus nonPresent : List.of(
                AttendanceStatus.ABSENT, AttendanceStatus.LEAVE, AttendanceStatus.HALF_DAY)) {
            MarkAttendanceRequest nonPresentOt = new MarkAttendanceRequest();
            nonPresentOt.setGuardId(101L);
            nonPresentOt.setStatus(nonPresent);
            nonPresentOt.setOvertime(true);

            assertThatThrownBy(() -> attendanceService.markAttendance(10L, nonPresentOt))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("PRESENT");
        }
    }
}
