package com.bss.security.controller;

import com.bss.security.dto.request.CreateApplicationRequest;
import com.bss.security.dto.response.ApplicationResponse;
import com.bss.security.security.UserPrincipal;
import com.bss.security.service.ApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

@RestController
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping(value = "/api/jobs/{jobId}/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<ApplicationResponse> applyForJob(
            @PathVariable Long jobId,
            @Valid @ModelAttribute CreateApplicationRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {

        ApplicationResponse response = applicationService.applyForJob(
                jobId, request, currentUser.getId(), extractIp(httpRequest), httpRequest.getHeader("User-Agent"));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/api/applications/my")
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<List<ApplicationResponse>> getMyApplications(
            @AuthenticationPrincipal UserPrincipal currentUser) {

        return ResponseEntity.ok(applicationService.getMyApplications(currentUser.getId()));
    }

    @GetMapping("/api/applications/my/{id}")
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<ApplicationResponse> getMyApplicationById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        return ResponseEntity.ok(applicationService.getMyApplicationById(id, currentUser.getId()));
    }

    @PatchMapping("/api/applications/my/{id}/withdraw-consent")
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<ApplicationResponse> withdrawFutureConsent(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {

        ApplicationResponse updated = applicationService.withdrawConsentByApplicant(
                id, currentUser.getId(), extractIp(httpRequest), httpRequest.getHeader("User-Agent"));
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/api/applications/{id}/photo")
    @PreAuthorize("hasAnyRole('APPLICANT', 'ADMIN')")
    public ResponseEntity<Resource> viewCandidatePhoto(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {

        Resource photo = applicationService.getCandidatePhotoForDownload(
                id, currentUser, extractIp(httpRequest), httpRequest.getHeader("User-Agent"));
        String mimeType = applicationService.getCandidatePhotoMimeType(id);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(mimeType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"candidate_photo_" + id + "\"")
                .body(photo);
    }

    @GetMapping("/api/applications/{id}/resume")
    @PreAuthorize("hasAnyRole('APPLICANT', 'ADMIN')")
    public ResponseEntity<Resource> downloadResume(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        Resource resource = applicationService.getResumeForDownload(id, currentUser);
        String downloadFileName = applicationService.getResumeFileName(id);

        String contentType = "application/octet-stream";
        try {
            String probeContentType = Files.probeContentType(Paths.get(resource.getFile().getAbsolutePath()));
            if (probeContentType != null) {
                contentType = probeContentType;
            }
        } catch (IOException ignored) {
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + downloadFileName + "\"")
                .body(resource);
    }

    private String extractIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
