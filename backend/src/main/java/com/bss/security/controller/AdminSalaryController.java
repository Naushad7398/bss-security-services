package com.bss.security.controller;

import com.bss.security.dto.request.SaveEmployeeSalaryRequest;
import com.bss.security.dto.response.EmployeeSalaryResponse;
import com.bss.security.dto.response.GuardSalaryOverviewResponse;
import com.bss.security.security.UserPrincipal;
import com.bss.security.service.EmployeeSalaryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/salaries")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSalaryController {

    private final EmployeeSalaryService salaryService;

    public AdminSalaryController(EmployeeSalaryService salaryService) {
        this.salaryService = salaryService;
    }

    @GetMapping
    public ResponseEntity<List<GuardSalaryOverviewResponse>> getAllGuardSalaries(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long supervisorId,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(
                salaryService.getAllGuardSalaryOverviews(search, supervisorId, site, active));
    }

    @GetMapping("/guard/{guardId}/history")
    public ResponseEntity<List<EmployeeSalaryResponse>> getGuardSalaryHistory(@PathVariable Long guardId) {
        return ResponseEntity.ok(salaryService.getGuardSalaryHistory(guardId));
    }

    @PostMapping
    public ResponseEntity<EmployeeSalaryResponse> saveOrUpdateGuardSalary(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody SaveEmployeeSalaryRequest request) {
        EmployeeSalaryResponse saved = salaryService.saveOrUpdateGuardSalary(currentUser.getId(), request);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }
}
