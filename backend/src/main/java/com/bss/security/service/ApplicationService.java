package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.CreateApplicationRequest;
import com.bss.security.dto.request.UpdateApplicationStatusRequest;
import com.bss.security.dto.response.ApplicationResponse;
import com.bss.security.dto.response.FutureCandidateResponse;
import com.bss.security.entity.*;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.exception.ResourceNotFoundException;
import com.bss.security.repository.ApplicationDocumentRepository;
import com.bss.security.repository.ApplicationRepository;
import com.bss.security.repository.JobRepository;
import com.bss.security.repository.UserRepository;
import com.bss.security.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationDocumentRepository documentRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final DocumentAuditService auditService;
    private final Clock clock;
    private final int futureCandidateRetentionDays;

    public ApplicationService(ApplicationRepository applicationRepository,
                              ApplicationDocumentRepository documentRepository,
                              JobRepository jobRepository,
                              UserRepository userRepository,
                              FileStorageService fileStorageService,
                              DocumentAuditService auditService,
                              Clock attendanceClock,
                              @Value("${app.retention.future-candidates-days:365}") int futureCandidateRetentionDays) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
        this.clock = attendanceClock;
        this.futureCandidateRetentionDays = Math.max(futureCandidateRetentionDays, 1);
    }

    @Transactional
    public ApplicationResponse applyForJob(Long jobId, CreateApplicationRequest request, Long userId,
                                           String ipAddress, String userAgent) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (user.getRole() != Role.APPLICANT) {
            throw new AccessDeniedException("Only applicants can submit job applications");
        }

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));

        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new BadRequestException("Applications are only accepted for PUBLISHED jobs. Current job status: " + job.getStatus());
        }

        if (applicationRepository.existsByUserIdAndJobId(userId, jobId)) {
            throw new DuplicateResourceException("You have already applied for this job position: " + job.getTitle());
        }

        if (!request.isDeclarationAccepted()) {
            throw new BadRequestException("You must accept the mandatory declaration before submitting");
        }

        FileStorageService.StoredFileMetadata photoMeta = fileStorageService.storeCandidatePhoto(request.getPhoto());

        Application application = new Application();
        application.setJob(job);
        application.setUser(user);
        application.setFullName(request.getFullName().trim());
        application.setEmail(user.getEmail().trim().toLowerCase());
        application.setPhone(request.getPhone().trim());
        application.setAddress(request.getAddress().trim());
        application.setHeightFeet(request.getHeightFeet());
        application.setHeightInches(request.getHeightInches());
        application.setPhotoPath(photoMeta.storageReference());
        application.setDeclarationAccepted(true);
        application.setFutureRecruitmentConsent(request.isFutureRecruitmentConsent());
        application.setConsentWithdrawn(false);
        application.setStatus(ApplicationStatus.PENDING);
        application.setDocumentVerificationStatus(DocumentVerificationStatus.NOT_SUBMITTED);

        Application savedApplication = applicationRepository.saveAndFlush(application);

        UserPrincipal actor = UserPrincipal.create(user);
        auditService.recordAudit(
                savedApplication, null, null, actor,
                DocumentAuditAction.UPLOAD, "SUCCESS", ipAddress, userAgent);

        return ApplicationResponse.fromEntity(savedApplication);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications(Long userId) {
        List<Application> apps = applicationRepository.findByUserIdOrderByAppliedAtDesc(userId);
        return attachDocuments(apps);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getMyApplicationById(Long applicationId, Long userId) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (!application.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Access denied: you do not have permission to view this application");
        }

        List<ApplicationDocument> docs = documentRepository.findByApplicationIdWithAdmin(applicationId);
        return ApplicationResponse.fromEntity(application, docs);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getAllApplicationsForAdmin(
            String search, String jobTitle, LocalDate appliedDate, ApplicationStatus status) {
        List<Application> apps = applicationRepository.findAllByOrderByAppliedAtDesc();
        String normalizedSearch = StringUtils.hasText(search) ? search.trim().toLowerCase() : null;
        String normalizedJobTitle = StringUtils.hasText(jobTitle) ? jobTitle.trim().toLowerCase() : null;

        List<Application> filtered = apps.stream()
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> normalizedJobTitle == null
                        || (a.getJob() != null && a.getJob().getTitle() != null
                            && a.getJob().getTitle().toLowerCase().equals(normalizedJobTitle)))
                .filter(a -> appliedDate == null
                        || (a.getAppliedAt() != null && a.getAppliedAt().toLocalDate().equals(appliedDate)))
                .filter(a -> normalizedSearch == null
                        || String.valueOf(a.getId()).contains(normalizedSearch)
                        || (a.getFullName() != null && a.getFullName().toLowerCase().contains(normalizedSearch))
                        || (a.getPhone() != null && a.getPhone().toLowerCase().contains(normalizedSearch))
                        || (a.getEmail() != null && a.getEmail().toLowerCase().contains(normalizedSearch))
                        || (a.getAddress() != null && a.getAddress().toLowerCase().contains(normalizedSearch))
                        || (a.getJob() != null && a.getJob().getTitle() != null
                            && a.getJob().getTitle().toLowerCase().contains(normalizedSearch)))
                .collect(Collectors.toList());

        return attachDocuments(filtered);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getApplicationByIdForAdmin(Long applicationId) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));
        List<ApplicationDocument> docs = documentRepository.findByApplicationIdWithAdmin(applicationId);
        return ApplicationResponse.fromEntity(application, docs);
    }

    @Transactional
    public ApplicationResponse approveApplication(Long applicationId, Long adminId) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        User admin = loadAdminUser(adminId);
        application.setStatus(ApplicationStatus.APPROVED);
        application.setRejectionReason(null);
        application.setRetentionExpiresAt(null);
        application.setReviewedAt(LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE)));
        application.setReviewedByAdmin(admin);
        if (application.getDocumentVerificationStatus() == null) {
            application.setDocumentVerificationStatus(DocumentVerificationStatus.NOT_SUBMITTED);
        }

        Application updated = applicationRepository.save(application);
        return ApplicationResponse.fromEntity(updated, documentRepository.findByApplicationIdWithAdmin(applicationId));
    }

    @Transactional
    public ApplicationResponse rejectApplication(Long applicationId, Long adminId, String rejectionReason) {
        if (!StringUtils.hasText(rejectionReason)) {
            throw new BadRequestException("A rejection reason is required when rejecting an application");
        }

        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (application.getOnboardedGuard() != null) {
            throw new BadRequestException("Cannot reject an application that has already been onboarded as an employee");
        }

        User admin = loadAdminUser(adminId);
        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE));

        application.setStatus(ApplicationStatus.REJECTED);
        application.setRejectionReason(rejectionReason.trim());
        application.setReviewedAt(now);
        application.setReviewedByAdmin(admin);

        if (application.isFutureRecruitmentConsent() && !application.isConsentWithdrawn()) {
            application.setRetentionExpiresAt(now.plusDays(futureCandidateRetentionDays));
        } else {
            application.setRetentionExpiresAt(now);
        }

        // Do not retain verification documents when an application is rejected
        List<ApplicationDocument> existingDocs = documentRepository.findByApplicationIdWithAdmin(applicationId);
        for (ApplicationDocument doc : existingDocs) {
            fileStorageService.deleteVerificationDocument(doc.getStorageReference());
            documentRepository.delete(doc);
        }
        application.setDocumentVerificationStatus(DocumentVerificationStatus.NOT_SUBMITTED);
        application.setDocumentsSubmittedAt(null);
        application.setDocumentsVerifiedAt(null);
        application.setDocumentsVerifiedByAdmin(null);
        application.setDocumentReuploadReason(null);

        Application updated = applicationRepository.save(application);
        return ApplicationResponse.fromEntity(updated);
    }

    @Transactional
    public ApplicationResponse updateApplicationStatus(Long applicationId, Long adminId, UpdateApplicationStatusRequest request) {
        if (request.getStatus() == ApplicationStatus.APPROVED) {
            return approveApplication(applicationId, adminId);
        }
        if (request.getStatus() == ApplicationStatus.REJECTED) {
            return rejectApplication(applicationId, adminId, request.getRejectionReason());
        }
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));
        if (application.getOnboardedGuard() != null) {
            throw new BadRequestException("Cannot revert status of an onboarded application");
        }
        application.setStatus(ApplicationStatus.PENDING);
        application.setRejectionReason(null);
        application.setReviewedAt(LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE)));
        application.setReviewedByAdmin(loadAdminUser(adminId));
        Application updated = applicationRepository.save(application);
        return ApplicationResponse.fromEntity(updated, documentRepository.findByApplicationIdWithAdmin(applicationId));
    }

    @Transactional(readOnly = true)
    public List<FutureCandidateResponse> getFutureCandidates(String search) {
        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE));
        List<Application> candidates = applicationRepository.findActiveFutureCandidates(now);
        String q = StringUtils.hasText(search) ? search.trim().toLowerCase() : null;

        return candidates.stream()
                .filter(a -> q == null
                        || (a.getFullName() != null && a.getFullName().toLowerCase().contains(q))
                        || (a.getPhone() != null && a.getPhone().toLowerCase().contains(q))
                        || (a.getJob() != null && a.getJob().getTitle() != null
                            && a.getJob().getTitle().toLowerCase().contains(q))
                        || (a.getRejectionReason() != null && a.getRejectionReason().toLowerCase().contains(q)))
                .map(FutureCandidateResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public FutureCandidateResponse markFutureCandidateContacted(Long applicationId, String notes) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (application.getStatus() != ApplicationStatus.REJECTED
                || !application.isFutureRecruitmentConsent()
                || application.isConsentWithdrawn()) {
            throw new BadRequestException("Candidate is not available in the future contact pool");
        }

        application.setFutureContactedAt(LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE)));
        if (StringUtils.hasText(notes)) {
            application.setFutureContactNotes(notes.trim());
        }
        Application updated = applicationRepository.save(application);
        return FutureCandidateResponse.fromEntity(updated);
    }

    @Transactional
    public ApplicationResponse withdrawConsentByApplicant(Long applicationId, Long userId,
                                                          String ipAddress, String userAgent) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (!application.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Access denied: you do not own this application");
        }

        applyConsentWithdrawal(application, UserPrincipal.create(application.getUser()), ipAddress, userAgent);
        Application updated = applicationRepository.save(application);
        return ApplicationResponse.fromEntity(updated, documentRepository.findByApplicationIdWithAdmin(applicationId));
    }

    @Transactional
    public void withdrawConsentByAdmin(Long applicationId, UserPrincipal adminActor,
                                       String ipAddress, String userAgent) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        applyConsentWithdrawal(application, adminActor, ipAddress, userAgent);
        applicationRepository.save(application);
    }

    private void applyConsentWithdrawal(Application application, UserPrincipal actor,
                                        String ipAddress, String userAgent) {
        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE));
        application.setFutureRecruitmentConsent(false);
        application.setConsentWithdrawn(true);
        application.setConsentWithdrawnAt(now);
        application.setRetentionExpiresAt(now);

        // If rejected, immediately purge private candidate photo to avoid unnecessary retention
        if (application.getStatus() == ApplicationStatus.REJECTED && StringUtils.hasText(application.getPhotoPath())) {
            fileStorageService.deleteCandidatePhoto(application.getPhotoPath());
            application.setPhotoPath(null);
            auditService.recordAudit(
                    application, null, null, actor,
                    DocumentAuditAction.PHOTO_DELETE, "SUCCESS", ipAddress, userAgent);
        }
    }

    @Transactional
    public Resource getCandidatePhotoForDownload(Long applicationId, UserPrincipal currentUser,
                                                 String ipAddress, String userAgent) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        boolean isAdmin = hasRole(currentUser, "ROLE_ADMIN");
        boolean isOwner = application.getUser().getId().equals(currentUser.getId());

        if (!isAdmin && !isOwner) {
            auditService.recordDeniedAudit(
                    application.getId(), null, null, currentUser,
                    DocumentAuditAction.PHOTO_VIEW, ipAddress, userAgent);
            throw new AccessDeniedException("Access denied: you are not authorized to view this photograph");
        }

        if (!StringUtils.hasText(application.getPhotoPath())) {
            throw new ResourceNotFoundException("Candidate photograph not available");
        }

        Resource photo = fileStorageService.loadCandidatePhoto(application.getPhotoPath());
        auditService.recordAudit(
                application, null, null, currentUser,
                DocumentAuditAction.PHOTO_VIEW, "SUCCESS", ipAddress, userAgent);
        return photo;
    }

    @Transactional(readOnly = true)
    public String getCandidatePhotoMimeType(Long applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));
        return fileStorageService.detectPhotoMimeType(application.getPhotoPath());
    }

    @Transactional(readOnly = true)
    public Resource getResumeForDownload(Long applicationId, UserPrincipal currentUser) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        boolean isAdmin = hasRole(currentUser, "ROLE_ADMIN");
        if (!isAdmin && !application.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Access denied: you do not have permission to download this resume");
        }

        if (!StringUtils.hasText(application.getResumePath())) {
            throw new ResourceNotFoundException("Resume not attached to this application");
        }
        return fileStorageService.loadResumeAsResource(application.getResumePath());
    }

    @Transactional(readOnly = true)
    public String getResumeFileName(Long applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));
        String extension = "";
        if (application.getResumePath() != null) {
            int dot = application.getResumePath().lastIndexOf('.');
            if (dot != -1) {
                extension = application.getResumePath().substring(dot);
            }
        }
        return "Resume_" + application.getFullName().replaceAll("[^a-zA-Z0-9]", "_") + extension;
    }

    private List<ApplicationResponse> attachDocuments(List<Application> applications) {
        if (applications.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = applications.stream().map(Application::getId).collect(Collectors.toList());
        Map<Long, List<ApplicationDocument>> docsByAppId = documentRepository.findByApplicationIdIn(ids).stream()
                .collect(Collectors.groupingBy(d -> d.getApplication().getId()));

        return applications.stream()
                .map(app -> ApplicationResponse.fromEntity(app, docsByAppId.getOrDefault(app.getId(), List.of())))
                .collect(Collectors.toList());
    }

    private User loadAdminUser(Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        if (admin.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only administrators can perform this action");
        }
        return admin;
    }

    private boolean hasRole(UserPrincipal principal, String role) {
        return principal != null && principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(role));
    }
}
