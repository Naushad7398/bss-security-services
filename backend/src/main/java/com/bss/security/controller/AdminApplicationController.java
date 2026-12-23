package com.bss.security.controller;

import com.bss.security.dto.request.FutureContactNoteRequest;
import com.bss.security.dto.request.RejectApplicationRequest;
import com.bss.security.dto.request.UpdateApplicationStatusRequest;
import com.bss.security.dto.response.ApplicationResponse;
import com.bss.security.dto.response.FutureCandidateResponse;
import com.bss.security.entity.ApplicationStatus;
import com.bss.security.security.UserPrincipal;
import com.bss.security.service.ApplicationService;
import com.bss.security.service.DataRetentionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/applications")
@PreAuthorize("hasRole('ADMIN')")
public class AdminApplicationController {

    private final ApplicationService applicationService;
    private final DataRetentionService dataRetentionService;

    public AdminApplicationController(ApplicationService applicationService,
                                      DataRetentionService dataRetentionService) {
        this.applicationService = applicationService;
        this.dataRetentionService = dataRetentionService;
    }

    @GetMapping
    public ResponseEntity<List<ApplicationResponse>> getAllApplications(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String jobTitle,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appliedDate,
            @RequestParam(required = false) ApplicationStatus status) {

        return ResponseEntity.ok(applicationService.getAllApplicationsForAdmin(search, jobTitle, appliedDate, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApplicationResponse> getApplicationById(@PathVariable Long id) {
        return ResponseEntity.ok(applicationService.getApplicationByIdForAdmin(id));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<ApplicationResponse> approveApplication(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        return ResponseEntity.ok(applicationService.approveApplication(id, currentUser.getId()));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<ApplicationResponse> rejectApplication(
            @PathVariable Long id,
            @Valid @RequestBody RejectApplicationRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        return ResponseEntity.ok(
                applicationService.rejectApplication(id, currentUser.getId(), request.getRejectionReason()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApplicationResponse> updateApplicationStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateApplicationStatusRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        return ResponseEntity.ok(applicationService.updateApplicationStatus(id, currentUser.getId(), request));
    }

    @GetMapping("/future-candidates")
    public ResponseEntity<List<FutureCandidateResponse>> getFutureCandidates(
            @RequestParam(required = false) String search) {

        return ResponseEntity.ok(applicationService.getFutureCandidates(search));
    }

    @PatchMapping("/future-candidates/{id}/contact")
    public ResponseEntity<FutureCandidateResponse> markFutureCandidateContacted(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) FutureContactNoteRequest request) {

        String notes = request != null ? request.getNotes() : null;
        return ResponseEntity.ok(applicationService.markFutureCandidateContacted(id, notes));
    }

    @PatchMapping("/future-candidates/{id}/withdraw-consent")
    public ResponseEntity<Void> withdrawFutureConsent(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {

        applicationService.withdrawConsentByAdmin(
                id, currentUser, extractIp(httpRequest), httpRequest.getHeader("User-Agent"));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/retention/cleanup")
    public ResponseEntity<Map<String, Integer>> runRetentionCleanup() {
        int cleaned = dataRetentionService.purgeExpiredRejectedApplicationData();
        return ResponseEntity.ok(Map.of("cleanedApplications", cleaned));
    }

    private String extractIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
