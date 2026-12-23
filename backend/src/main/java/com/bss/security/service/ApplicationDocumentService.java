package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.RequestReuploadRequest;
import com.bss.security.dto.response.ApplicationDocumentResponse;
import com.bss.security.dto.response.ApplicationResponse;
import com.bss.security.entity.*;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.ResourceNotFoundException;
import com.bss.security.repository.ApplicationDocumentRepository;
import com.bss.security.repository.ApplicationRepository;
import com.bss.security.repository.UserRepository;
import com.bss.security.security.UserPrincipal;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ApplicationDocumentService {

    public record DocumentContentPayload(Resource resource, String filename, String mimeType) {
    }

    private final ApplicationRepository applicationRepository;
    private final ApplicationDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final DocumentAuditService auditService;
    private final Clock clock;

    public ApplicationDocumentService(ApplicationRepository applicationRepository,
                                      ApplicationDocumentRepository documentRepository,
                                      UserRepository userRepository,
                                      FileStorageService fileStorageService,
                                      DocumentAuditService auditService,
                                      Clock attendanceClock) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
        this.clock = attendanceClock;
    }

    @Transactional
    public ApplicationResponse submitApplicantDocuments(
            Long applicationId,
            Long applicantUserId,
            IdentityDocumentMethod identityMethod,
            String alternativeDocumentLabel,
            MultipartFile identityDocumentFile,
            MultipartFile tenthMarksheetFile,
            boolean declarationAccepted,
            String ipAddress,
            String userAgent) {

        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        User applicant = userRepository.findById(applicantUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserPrincipal actor = UserPrincipal.create(applicant);

        if (!application.getUser().getId().equals(applicantUserId)) {
            auditService.recordDeniedAudit(
                    application.getId(), null, null, actor,
                    DocumentAuditAction.UPLOAD, ipAddress, userAgent);
            throw new AccessDeniedException("Access denied: you can only submit documents for your own application");
        }

        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw new BadRequestException("Document submission is only enabled for APPROVED applications");
        }

        if (application.getDocumentVerificationStatus() == DocumentVerificationStatus.VERIFIED) {
            throw new BadRequestException("Verified documents cannot be modified unless an authorized re-upload is requested");
        }

        if (!declarationAccepted) {
            throw new BadRequestException("You must accept the document verification declaration before submitting");
        }

        List<ApplicationDocument> existingDocs = documentRepository.findByApplicationIdWithAdmin(applicationId);
        Map<DocumentType, ApplicationDocument> existingByType = existingDocs.stream()
                .collect(Collectors.toMap(ApplicationDocument::getDocumentType, d -> d, (a, b) -> a));

        ApplicationDocument existingIdentity = existingByType.get(DocumentType.IDENTITY_DOCUMENT);
        ApplicationDocument existingMarksheet = existingByType.get(DocumentType.TENTH_MARKSHEET);

        boolean hasIdentityFile = identityDocumentFile != null && !identityDocumentFile.isEmpty();
        boolean hasMarksheetFile = tenthMarksheetFile != null && !tenthMarksheetFile.isEmpty();

        if (existingIdentity == null && !hasIdentityFile) {
            throw new BadRequestException("Identity document (Masked Aadhaar or Alternative ID) is required");
        }
        if (existingIdentity != null
                && existingIdentity.getVerificationStatus() == DocumentVerificationStatus.REUPLOAD_REQUIRED
                && !hasIdentityFile) {
            throw new BadRequestException("Please upload a replacement Identity Document as requested");
        }
        if (existingIdentity != null
                && existingIdentity.getVerificationStatus() == DocumentVerificationStatus.VERIFIED
                && hasIdentityFile) {
            throw new BadRequestException("Identity document is already verified and locked against modification");
        }

        if (existingMarksheet == null && !hasMarksheetFile) {
            throw new BadRequestException("10th Marksheet document is required");
        }
        if (existingMarksheet != null
                && existingMarksheet.getVerificationStatus() == DocumentVerificationStatus.REUPLOAD_REQUIRED
                && !hasMarksheetFile) {
            throw new BadRequestException("Please upload a replacement 10th Marksheet as requested");
        }
        if (existingMarksheet != null
                && existingMarksheet.getVerificationStatus() == DocumentVerificationStatus.VERIFIED
                && hasMarksheetFile) {
            throw new BadRequestException("10th Marksheet is already verified and locked against modification");
        }

        if (hasIdentityFile) {
            if (identityMethod == null) {
                throw new BadRequestException("Please select an identity document option (Masked Aadhaar or Alternative ID)");
            }
            if (identityMethod == IdentityDocumentMethod.ALTERNATIVE_ID && !StringUtils.hasText(alternativeDocumentLabel)) {
                throw new BadRequestException("Please specify the alternative identity document type (e.g., PAN Card, Voter ID)");
            }
            ApplicationDocument savedIdentity = upsertDocument(
                    application,
                    existingIdentity,
                    DocumentType.IDENTITY_DOCUMENT,
                    identityMethod,
                    identityMethod == IdentityDocumentMethod.ALTERNATIVE_ID ? alternativeDocumentLabel.trim() : null,
                    identityDocumentFile,
                    "Identity document"
            );
            auditService.recordAudit(
                    application, savedIdentity, DocumentType.IDENTITY_DOCUMENT, actor,
                    DocumentAuditAction.UPLOAD, "SUCCESS", ipAddress, userAgent);
        }

        if (hasMarksheetFile) {
            ApplicationDocument savedMarksheet = upsertDocument(
                    application,
                    existingMarksheet,
                    DocumentType.TENTH_MARKSHEET,
                    null,
                    null,
                    tenthMarksheetFile,
                    "10th Marksheet"
            );
            auditService.recordAudit(
                    application, savedMarksheet, DocumentType.TENTH_MARKSHEET, actor,
                    DocumentAuditAction.UPLOAD, "SUCCESS", ipAddress, userAgent);
        }

        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE));
        application.setDocumentVerificationStatus(DocumentVerificationStatus.SUBMITTED);
        application.setDocumentsSubmittedAt(now);
        application.setDocumentReuploadReason(null);
        Application savedApp = applicationRepository.save(application);

        List<ApplicationDocument> updatedDocs = documentRepository.findByApplicationIdWithAdmin(applicationId);
        return ApplicationResponse.fromEntity(savedApp, updatedDocs);
    }

    @Transactional(readOnly = true)
    public List<ApplicationDocumentResponse> getDocumentsForApplicant(Long applicationId, Long applicantUserId) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (!application.getUser().getId().equals(applicantUserId)) {
            throw new AccessDeniedException("Access denied: you do not own this application");
        }

        return documentRepository.findByApplicationIdWithAdmin(applicationId).stream()
                .map(ApplicationDocumentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getApplicationsForAdminVerification(
            DocumentVerificationStatus statusFilter, String search) {
        List<Application> approvedApps = applicationRepository.findByStatusWithDetails(ApplicationStatus.APPROVED);
        String q = StringUtils.hasText(search) ? search.trim().toLowerCase() : null;

        List<Application> filtered = approvedApps.stream()
                .filter(a -> statusFilter == null || a.getDocumentVerificationStatus() == statusFilter)
                .filter(a -> q == null
                        || String.valueOf(a.getId()).contains(q)
                        || (a.getFullName() != null && a.getFullName().toLowerCase().contains(q))
                        || (a.getPhone() != null && a.getPhone().toLowerCase().contains(q))
                        || (a.getJob() != null && a.getJob().getTitle() != null
                            && a.getJob().getTitle().toLowerCase().contains(q)))
                .collect(Collectors.toList());

        if (filtered.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = filtered.stream().map(Application::getId).collect(Collectors.toList());
        Map<Long, List<ApplicationDocument>> docsByAppId = documentRepository.findByApplicationIdIn(ids).stream()
                .collect(Collectors.groupingBy(d -> d.getApplication().getId()));

        return filtered.stream()
                .map(a -> ApplicationResponse.fromEntity(a, docsByAppId.getOrDefault(a.getId(), List.of())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ApplicationDocumentResponse> getDocumentsForAdmin(Long applicationId) {
        if (!applicationRepository.existsById(applicationId)) {
            throw new ResourceNotFoundException("Application not found with id: " + applicationId);
        }
        return documentRepository.findByApplicationIdWithAdmin(applicationId).stream()
                .map(ApplicationDocumentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public ApplicationResponse verifyDocuments(Long applicationId, Long adminId, String ipAddress, String userAgent) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw new BadRequestException("Only APPROVED applications can have documents verified");
        }

        List<ApplicationDocument> docs = documentRepository.findByApplicationIdWithAdmin(applicationId);
        boolean hasIdentity = docs.stream().anyMatch(d -> d.getDocumentType() == DocumentType.IDENTITY_DOCUMENT);
        boolean hasMarksheet = docs.stream().anyMatch(d -> d.getDocumentType() == DocumentType.TENTH_MARKSHEET);

        if (!hasIdentity || !hasMarksheet) {
            throw new BadRequestException("Both Identity Document and 10th Marksheet must be submitted before verification");
        }

        User admin = loadAdminUser(adminId);
        UserPrincipal adminActor = UserPrincipal.create(admin);
        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE));

        for (ApplicationDocument doc : docs) {
            doc.setVerificationStatus(DocumentVerificationStatus.VERIFIED);
            doc.setReuploadReason(null);
            doc.setVerifiedAt(now);
            doc.setVerifiedByAdmin(admin);
            ApplicationDocument savedDoc = documentRepository.save(doc);

            auditService.recordAudit(
                    application, savedDoc, savedDoc.getDocumentType(), adminActor,
                    DocumentAuditAction.VERIFY, "SUCCESS", ipAddress, userAgent);
        }

        application.setDocumentVerificationStatus(DocumentVerificationStatus.VERIFIED);
        application.setDocumentsVerifiedAt(now);
        application.setDocumentsVerifiedByAdmin(admin);
        application.setDocumentReuploadReason(null);
        Application updated = applicationRepository.save(application);

        return ApplicationResponse.fromEntity(updated, docs);
    }

    @Transactional
    public ApplicationResponse requestReupload(Long applicationId, Long adminId, RequestReuploadRequest request,
                                               String ipAddress, String userAgent) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw new BadRequestException("Re-upload requests can only be issued for APPROVED applications");
        }

        if (application.getOnboardedGuard() != null) {
            throw new BadRequestException("Cannot request document re-upload after employee onboarding is complete");
        }

        List<ApplicationDocument> docs = documentRepository.findByApplicationIdWithAdmin(applicationId);
        if (docs.isEmpty()) {
            throw new BadRequestException("No documents have been submitted yet for this application");
        }

        String target = StringUtils.hasText(request.getDocumentType())
                ? request.getDocumentType().trim().toUpperCase()
                : "ALL";
        DocumentType targetedType = null;
        if (!"ALL".equals(target)) {
            try {
                targetedType = DocumentType.valueOf(target);
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid target document type: " + target);
            }
        }

        User admin = loadAdminUser(adminId);
        UserPrincipal adminActor = UserPrincipal.create(admin);
        String reason = request.getReason().trim();

        boolean matchedAny = false;
        for (ApplicationDocument doc : docs) {
            if (targetedType == null || doc.getDocumentType() == targetedType) {
                doc.setVerificationStatus(DocumentVerificationStatus.REUPLOAD_REQUIRED);
                doc.setReuploadReason(reason);
                doc.setVerifiedAt(null);
                doc.setVerifiedByAdmin(null);
                ApplicationDocument savedDoc = documentRepository.save(doc);
                matchedAny = true;

                auditService.recordAudit(
                        application, savedDoc, savedDoc.getDocumentType(), adminActor,
                        DocumentAuditAction.REQUEST_REUPLOAD, "SUCCESS", ipAddress, userAgent);
            }
        }

        if (!matchedAny) {
            throw new BadRequestException("Target document not found for re-upload request");
        }

        application.setDocumentVerificationStatus(DocumentVerificationStatus.REUPLOAD_REQUIRED);
        application.setDocumentReuploadReason(reason);
        application.setDocumentsVerifiedAt(null);
        application.setDocumentsVerifiedByAdmin(null);
        Application updated = applicationRepository.save(application);

        return ApplicationResponse.fromEntity(updated, docs);
    }

    @Transactional
    public DocumentContentPayload getDocumentContent(
            Long documentId,
            UserPrincipal actor,
            boolean isDownload,
            Long expectedApplicationId,
            String ipAddress,
            String userAgent) {

        ApplicationDocument doc = documentRepository.findByIdWithApplication(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));

        Application application = doc.getApplication();
        if (expectedApplicationId != null && !application.getId().equals(expectedApplicationId)) {
            throw new ResourceNotFoundException("Document does not belong to application " + expectedApplicationId);
        }

        boolean isAdmin = actor != null && actor.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isOwner = actor != null && application.getUser().getId().equals(actor.getId());

        DocumentAuditAction action = isDownload ? DocumentAuditAction.DOWNLOAD : DocumentAuditAction.VIEW;

        if (!isAdmin && !isOwner) {
            auditService.recordDeniedAudit(
                    application.getId(), doc.getId(), doc.getDocumentType(), actor,
                    action, ipAddress, userAgent);
            throw new AccessDeniedException("Access denied: you are not authorized to access this document");
        }

        Resource resource = fileStorageService.loadVerificationDocument(doc.getStorageReference());
        auditService.recordAudit(
                application, doc, doc.getDocumentType(), actor,
                action, "SUCCESS", ipAddress, userAgent);

        return new DocumentContentPayload(resource, doc.getOriginalFilename(), doc.getMimeType());
    }

    private ApplicationDocument upsertDocument(
            Application application,
            ApplicationDocument existing,
            DocumentType type,
            IdentityDocumentMethod identityMethod,
            String alternativeLabel,
            MultipartFile file,
            String label) {

        FileStorageService.StoredFileMetadata meta = fileStorageService.storeVerificationDocument(file, label);

        if (existing != null) {
            fileStorageService.deleteVerificationDocument(existing.getStorageReference());
        }

        ApplicationDocument doc = existing != null ? existing : new ApplicationDocument();
        doc.setApplication(application);
        doc.setDocumentType(type);
        doc.setIdentityMethod(identityMethod);
        doc.setAlternativeDocumentLabel(alternativeLabel);
        doc.setOriginalFilename(meta.originalFilename());
        doc.setMimeType(meta.mimeType());
        doc.setFileSize(meta.fileSize());
        doc.setStorageReference(meta.storageReference());
        doc.setEncrypted(true);
        doc.setVerificationStatus(DocumentVerificationStatus.SUBMITTED);
        doc.setReuploadReason(null);
        doc.setVerifiedAt(null);
        doc.setVerifiedByAdmin(null);

        return documentRepository.save(doc);
    }

    private User loadAdminUser(Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        if (admin.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only administrators can perform this action");
        }
        return admin;
    }
}
