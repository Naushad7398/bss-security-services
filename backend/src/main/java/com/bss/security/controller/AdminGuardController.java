package com.bss.security.controller;

import com.bss.security.dto.request.AssignGuardSupervisorRequest;
import com.bss.security.dto.request.CreateGuardRequest;
import com.bss.security.dto.request.OnboardEmployeeRequest;
import com.bss.security.dto.request.UpdateGuardRequest;
import com.bss.security.dto.request.UpdateGuardStatusRequest;
import com.bss.security.dto.response.OnboardingPrefillResponse;
import com.bss.security.dto.response.SecurityGuardResponse;
import com.bss.security.service.SecurityGuardService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/guards")
@PreAuthorize("hasRole('ADMIN')")
public class AdminGuardController {

    private final SecurityGuardService guardService;

    public AdminGuardController(SecurityGuardService guardService) {
        this.guardService = guardService;
    }

    @GetMapping
    public ResponseEntity<List<SecurityGuardResponse>> getAllGuards(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long supervisorId,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(guardService.getGuardsForAdmin(search, supervisorId, site, active));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SecurityGuardResponse> getGuardById(@PathVariable Long id) {
        return ResponseEntity.ok(guardService.getGuardById(id));
    }

    @GetMapping("/{id}/photo")
    public ResponseEntity<Resource> getGuardPhoto(@PathVariable Long id) {
        Resource photo = guardService.getGuardPhotoForAdmin(id);
        String mimeType = guardService.getGuardPhotoMimeType(id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(mimeType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"guard_photo_" + id + "\"")
                .body(photo);
    }

    @GetMapping("/onboard/{applicationId}/prefill")
    public ResponseEntity<OnboardingPrefillResponse> getOnboardingPrefill(@PathVariable Long applicationId) {
        return ResponseEntity.ok(guardService.getOnboardingPrefill(applicationId));
    }

    @PostMapping("/onboard/{applicationId}")
    public ResponseEntity<SecurityGuardResponse> createEmployeeFromApplication(
            @PathVariable Long applicationId,
            @Valid @RequestBody OnboardEmployeeRequest request) {
        SecurityGuardResponse created = guardService.createEmployeeFromApplication(applicationId, request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PostMapping
    public ResponseEntity<SecurityGuardResponse> createGuard(@Valid @RequestBody CreateGuardRequest request) {
        SecurityGuardResponse created = guardService.createGuard(request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SecurityGuardResponse> updateGuard(
            @PathVariable Long id,
            @Valid @RequestBody UpdateGuardRequest request) {
        return ResponseEntity.ok(guardService.updateGuard(id, request));
    }

    @PatchMapping("/{id}/assign-supervisor")
    public ResponseEntity<SecurityGuardResponse> assignSupervisor(
            @PathVariable Long id,
            @RequestBody AssignGuardSupervisorRequest request) {
        return ResponseEntity.ok(guardService.assignSupervisor(id, request.getSupervisorId()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<SecurityGuardResponse> updateGuardStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateGuardStatusRequest request) {
        return ResponseEntity.ok(guardService.updateGuardStatus(id, request.getActive()));
    }
}
