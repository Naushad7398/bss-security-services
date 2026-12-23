package com.bss.security.controller;

import com.bss.security.dto.response.ApplicationDocumentResponse;
import com.bss.security.dto.response.ApplicationResponse;
import com.bss.security.entity.IdentityDocumentMethod;
import com.bss.security.security.UserPrincipal;
import com.bss.security.service.ApplicationDocumentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/applications/my/{applicationId}/documents")
@PreAuthorize("hasRole('APPLICANT')")
public class ApplicantDocumentController {

    private final ApplicationDocumentService documentService;

    public ApplicantDocumentController(ApplicationDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public ResponseEntity<List<ApplicationDocumentResponse>> getMyDocuments(
            @PathVariable Long applicationId,
            @AuthenticationPrincipal UserPrincipal currentUser) {
        return ResponseEntity.ok(documentService.getDocumentsForApplicant(applicationId, currentUser.getId()));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApplicationResponse> uploadDocuments(
            @PathVariable Long applicationId,
            @RequestParam(required = false) IdentityDocumentMethod identityMethod,
            @RequestParam(required = false) String alternativeDocumentLabel,
            @RequestParam(required = false) MultipartFile identityDocument,
            @RequestParam(required = false) MultipartFile tenthMarksheet,
            @RequestParam(defaultValue = "false") boolean documentDeclarationAccepted,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {

        ApplicationResponse response = documentService.submitApplicantDocuments(
                applicationId,
                currentUser.getId(),
                identityMethod,
                alternativeDocumentLabel,
                identityDocument,
                tenthMarksheet,
                documentDeclarationAccepted,
                extractIp(httpRequest),
                httpRequest.getHeader("User-Agent")
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{documentId}/content")
    public ResponseEntity<Resource> viewOrDownloadMyDocument(
            @PathVariable Long applicationId,
            @PathVariable Long documentId,
            @RequestParam(defaultValue = "false") boolean download,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest httpRequest) {

        ApplicationDocumentService.DocumentContentPayload payload = documentService.getDocumentContent(
                documentId,
                currentUser,
                download,
                applicationId,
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
