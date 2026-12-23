package com.bss.security.controller;

import com.bss.security.dto.request.MarkAttendanceRequest;
import com.bss.security.dto.request.UpdateAttendanceRequest;
import com.bss.security.dto.response.*;
import com.bss.security.entity.AttendanceStatus;
import com.bss.security.security.UserPrincipal;
import com.bss.security.service.AttendanceService;
import com.bss.security.service.SecurityGuardService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/supervisor")
@PreAuthorize("hasRole('SUPERVISOR')")
public class SupervisorController {

    private final AttendanceService attendanceService;
    private final SecurityGuardService guardService;

    public SupervisorController(AttendanceService attendanceService, SecurityGuardService guardService) {
        this.attendanceService = attendanceService;
        this.guardService = guardService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<SupervisorDashboardResponse> getDashboard(
            @AuthenticationPrincipal UserPrincipal currentUser) {
        return ResponseEntity.ok(attendanceService.getSupervisorDashboard(currentUser.getId()));
    }

    @GetMapping("/guards")
    public ResponseEntity<List<SecurityGuardResponse>> getAssignedGuards(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(
                guardService.getGuardsForSupervisor(currentUser.getId(), search, site, active));
    }

    @GetMapping("/attendance/daily")
    public ResponseEntity<DailyAttendanceReportResponse> getDailyAttendance(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(
                attendanceService.getSupervisorDailyAttendance(currentUser.getId(), date, search, site, status));
    }

    @PostMapping("/attendance")
    public ResponseEntity<AttendanceResponse> markAttendance(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody MarkAttendanceRequest request) {
        AttendanceResponse created = attendanceService.markAttendance(currentUser.getId(), request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/attendance/{id}")
    public ResponseEntity<AttendanceResponse> updateAttendance(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateAttendanceRequest request) {
        return ResponseEntity.ok(attendanceService.updateAttendance(currentUser.getId(), id, request));
    }

    @DeleteMapping("/attendance/{id}")
    public ResponseEntity<Void> deleteAttendance(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable Long id) {
        attendanceService.deleteAttendance(currentUser.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/attendance/history")
    public ResponseEntity<List<AttendanceResponse>> getAttendanceHistory(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long guardId,
            @RequestParam(required = false) AttendanceStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String site) {
        return ResponseEntity.ok(
                attendanceService.getSupervisorAttendanceHistory(
                        currentUser.getId(), startDate, endDate, guardId, status, search, site));
    }

    @GetMapping("/attendance/monthly")
    public ResponseEntity<MonthlyAttendanceReportResponse> getMonthlyAttendanceReport(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(
                attendanceService.getSupervisorMonthlyReport(currentUser.getId(), year, month, site, search));
    }
}
