package com.bss.security.controller;

import com.bss.security.dto.request.RequestReuploadRequest;
import com.bss.security.dto.response.ApplicationDocumentResponse;
import com.bss.security.dto.response.ApplicationResponse;
import com.bss.security.entity.DocumentVerificationStatus;
import com.bss.security.security.UserPrincipal;
import com.bss.security.service.ApplicationDocumentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/documents")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDocumentController {

    private final ApplicationDocumentService documentService;

    public AdminDocumentController(ApplicationDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/applications")
    public ResponseEntity<List<ApplicationResponse>> getApprovedApplicationsForVerification(
            @RequestParam(required = false) DocumentVerificationStatus status,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(documentService.getApplicationsForAdminVerification(status, search));
    }

    @GetMapping("/applications/{applicationId}")
    public ResponseEntity<List<ApplicationDocumentResponse>> getDocumentsForApplication(
            @PathVariable Long applicationId) {
        return ResponseEntity.ok(documentService.getDocumentsForAdmin(applicationId));
    }

    @PatchMapping("/applications/{applicationId}/verify")
    public ResponseEntity<ApplicationResponse> verifyDocuments(
            @PathVariable Long applicationId,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(documentService.verifyDocuments(
                applicationId, currentUser.getId(), extractIp(httpRequest), httpRequest.getHeader("User-Agent")));
    }

    @PatchMapping("/applications/{applicationId}/request-reupload")
    public ResponseEntity<ApplicationResponse> requestReupload(
            @PathVariable Long applicationId,
            @Valid @RequestBody RequestReuploadRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(documentService.requestReupload(
                applicationId, currentUser.getId(), request, extractIp(httpRequest), httpRequest.getHeader("User-Agent")));
    }

    @GetMapping("/{documentId}/content")
    public ResponseEntity<Resource> viewOrDownloadDocument(
            @PathVariable Long documentId,
            @RequestParam(defaultValue = "false") boolean download,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {

        ApplicationDocumentService.DocumentContentPayload payload = documentService.getDocumentContent(
                documentId,
                currentUser,
                download,
                null,
                extractIp(httpRequest),
                httpRequest.getHeader("User-Agent")
        );

        String disposition = download ? "attachment" : "inline";
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(payload.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition + "; filename=\"" + payload.filename() + "\"")
                .body(payload.resource());
    }

    private String extractIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
