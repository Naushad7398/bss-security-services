package com.bss.security.controller;

import com.bss.security.dto.response.DailyAttendanceReportResponse;
import com.bss.security.dto.response.MonthlyAttendanceReportResponse;
import com.bss.security.service.AttendanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/attendance")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAttendanceController {

    private final AttendanceService attendanceService;

    public AdminAttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/daily")
    public ResponseEntity<DailyAttendanceReportResponse> getDailyAttendanceReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long supervisorId,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(
                attendanceService.getAdminDailyReport(date, supervisorId, site, status, search));
    }

    @GetMapping("/monthly")
    public ResponseEntity<MonthlyAttendanceReportResponse> getMonthlyAttendanceReport(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long supervisorId,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(
                attendanceService.getAdminMonthlyReport(year, month, supervisorId, site, search));
    }
}
