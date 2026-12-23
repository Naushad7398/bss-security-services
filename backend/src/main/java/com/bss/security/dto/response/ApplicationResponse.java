package com.bss.security.dto.response;

import com.bss.security.entity.Application;
import com.bss.security.entity.ApplicationDocument;
import com.bss.security.entity.ApplicationStatus;
import com.bss.security.entity.DocumentVerificationStatus;
import com.bss.security.entity.SecurityGuard;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class ApplicationResponse {

    private Long id;
    private Long jobId;
    private String jobTitle;
    private String department;
    private Long userId;
    private String applicantName;
    private String email;
    private String phone;
    private String address;
    private Integer heightFeet;
    private Integer heightInches;
    private String heightFormatted;
    private boolean hasPhoto;
    private String photoUrl;
    private boolean declarationAccepted;
    private boolean futureRecruitmentConsent;
    private boolean consentWithdrawn;
    private LocalDateTime consentWithdrawnAt;

    // Legacy optional fields preserved for existing records
    private String education;
    private String experience;
    private String skills;
    private String coverLetter;
    private boolean hasResume;
    private String resumeDownloadUrl;

    private ApplicationStatus status;
    private String rejectionReason;
    private LocalDateTime reviewedAt;
    private String reviewedByAdminName;

    private DocumentVerificationStatus documentVerificationStatus;
    private LocalDateTime documentsSubmittedAt;
    private LocalDateTime documentsVerifiedAt;
    private String documentsVerifiedByAdminName;
    private String documentReuploadReason;

    private boolean onboarded;
    private Long onboardedGuardId;
    private String onboardedEmployeeId;
    private LocalDateTime onboardedAt;

    private List<ApplicationDocumentResponse> documents = Collections.emptyList();
    private LocalDateTime appliedAt;
    private LocalDateTime updatedAt;

    public ApplicationResponse() {
    }

    public static ApplicationResponse fromEntity(Application application) {
        return fromEntity(application, Collections.emptyList());
    }

    public static ApplicationResponse fromEntity(Application application, List<ApplicationDocument> docs) {
        if (application == null) {
            return null;
        }
        boolean hasResume = application.getResumePath() != null && !application.getResumePath().trim().isEmpty();
        boolean hasPhoto = application.getPhotoPath() != null && !application.getPhotoPath().trim().isEmpty();

        ApplicationResponse dto = new ApplicationResponse();
        dto.setId(application.getId());
        dto.setJobId(application.getJob() != null ? application.getJob().getId() : null);
        dto.setJobTitle(application.getJob() != null ? application.getJob().getTitle() : null);
        dto.setDepartment(application.getJob() != null ? application.getJob().getDepartment() : null);
        dto.setUserId(application.getUser() != null ? application.getUser().getId() : null);
        dto.setApplicantName(application.getFullName());
        dto.setEmail(application.getEmail());
        dto.setPhone(application.getPhone());
        dto.setAddress(application.getAddress());
        dto.setHeightFeet(application.getHeightFeet());
        dto.setHeightInches(application.getHeightInches());
        dto.setHeightFormatted(formatHeight(application.getHeightFeet(), application.getHeightInches()));
        dto.setHasPhoto(hasPhoto);
        dto.setPhotoUrl(hasPhoto ? "/api/applications/" + application.getId() + "/photo" : null);
        dto.setDeclarationAccepted(application.isDeclarationAccepted());
        dto.setFutureRecruitmentConsent(application.isFutureRecruitmentConsent());
        dto.setConsentWithdrawn(application.isConsentWithdrawn());
        dto.setConsentWithdrawnAt(application.getConsentWithdrawnAt());

        dto.setEducation(application.getEducation());
        dto.setExperience(application.getExperience());
        dto.setSkills(application.getSkills());
        dto.setCoverLetter(application.getCoverLetter());
        dto.setHasResume(hasResume);
        dto.setResumeDownloadUrl(hasResume ? "/api/applications/" + application.getId() + "/resume" : null);

        dto.setStatus(application.getStatus());
        dto.setRejectionReason(application.getRejectionReason());
        dto.setReviewedAt(application.getReviewedAt());
        dto.setReviewedByAdminName(application.getReviewedByAdmin() != null ? application.getReviewedByAdmin().getFullName() : null);

        dto.setDocumentVerificationStatus(
                application.getDocumentVerificationStatus() != null
                        ? application.getDocumentVerificationStatus()
                        : DocumentVerificationStatus.NOT_SUBMITTED
        );
        dto.setDocumentsSubmittedAt(application.getDocumentsSubmittedAt());
        dto.setDocumentsVerifiedAt(application.getDocumentsVerifiedAt());
        dto.setDocumentsVerifiedByAdminName(
                application.getDocumentsVerifiedByAdmin() != null
                        ? application.getDocumentsVerifiedByAdmin().getFullName()
                        : null
        );
        dto.setDocumentReuploadReason(application.getDocumentReuploadReason());

        SecurityGuard guard = application.getOnboardedGuard();
        if (guard != null) {
            dto.setOnboarded(true);
            dto.setOnboardedGuardId(guard.getId());
            dto.setOnboardedEmployeeId(guard.getEmployeeId());
            dto.setOnboardedAt(guard.getCreatedAt());
        } else {
            dto.setOnboarded(false);
        }

        if (docs != null && !docs.isEmpty()) {
            dto.setDocuments(docs.stream().map(ApplicationDocumentResponse::fromEntity).collect(Collectors.toList()));
        }

        dto.setAppliedAt(application.getAppliedAt());
        dto.setUpdatedAt(application.getUpdatedAt());
        return dto;
    }

    public static String formatHeight(Integer feet, Integer inches) {
        if (feet == null) {
            return null;
        }
        int safeInches = inches != null ? inches : 0;
        return feet + " ft " + safeInches + " in";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getJobId() {
        return jobId;
    }

    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Integer getHeightFeet() {
        return heightFeet;
    }

    public void setHeightFeet(Integer heightFeet) {
        this.heightFeet = heightFeet;
    }

    public Integer getHeightInches() {
        return heightInches;
    }

    public void setHeightInches(Integer heightInches) {
        this.heightInches = heightInches;
    }

    public String getHeightFormatted() {
        return heightFormatted;
    }

    public void setHeightFormatted(String heightFormatted) {
        this.heightFormatted = heightFormatted;
    }

    public boolean isHasPhoto() {
        return hasPhoto;
    }

    public void setHasPhoto(boolean hasPhoto) {
        this.hasPhoto = hasPhoto;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public boolean isDeclarationAccepted() {
        return declarationAccepted;
    }

    public void setDeclarationAccepted(boolean declarationAccepted) {
        this.declarationAccepted = declarationAccepted;
    }

    public boolean isFutureRecruitmentConsent() {
        return futureRecruitmentConsent;
    }

    public void setFutureRecruitmentConsent(boolean futureRecruitmentConsent) {
        this.futureRecruitmentConsent = futureRecruitmentConsent;
    }

    public boolean isConsentWithdrawn() {
        return consentWithdrawn;
    }

    public void setConsentWithdrawn(boolean consentWithdrawn) {
        this.consentWithdrawn = consentWithdrawn;
    }

    public LocalDateTime getConsentWithdrawnAt() {
        return consentWithdrawnAt;
    }

    public void setConsentWithdrawnAt(LocalDateTime consentWithdrawnAt) {
        this.consentWithdrawnAt = consentWithdrawnAt;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public String getExperience() {
        return experience;
    }

    public void setExperience(String experience) {
        this.experience = experience;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public void setCoverLetter(String coverLetter) {
        this.coverLetter = coverLetter;
    }

    public boolean isHasResume() {
        return hasResume;
    }

    public void setHasResume(boolean hasResume) {
        this.hasResume = hasResume;
    }

    public String getResumeDownloadUrl() {
        return resumeDownloadUrl;
    }

    public void setResumeDownloadUrl(String resumeDownloadUrl) {
        this.resumeDownloadUrl = resumeDownloadUrl;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getReviewedByAdminName() {
        return reviewedByAdminName;
    }

    public void setReviewedByAdminName(String reviewedByAdminName) {
        this.reviewedByAdminName = reviewedByAdminName;
    }

    public DocumentVerificationStatus getDocumentVerificationStatus() {
        return documentVerificationStatus;
    }

    public void setDocumentVerificationStatus(DocumentVerificationStatus documentVerificationStatus) {
        this.documentVerificationStatus = documentVerificationStatus;
    }

    public LocalDateTime getDocumentsSubmittedAt() {
        return documentsSubmittedAt;
    }

    public void setDocumentsSubmittedAt(LocalDateTime documentsSubmittedAt) {
        this.documentsSubmittedAt = documentsSubmittedAt;
    }

    public LocalDateTime getDocumentsVerifiedAt() {
        return documentsVerifiedAt;
    }

    public void setDocumentsVerifiedAt(LocalDateTime documentsVerifiedAt) {
        this.documentsVerifiedAt = documentsVerifiedAt;
    }

    public String getDocumentsVerifiedByAdminName() {
        return documentsVerifiedByAdminName;
    }

    public void setDocumentsVerifiedByAdminName(String documentsVerifiedByAdminName) {
        this.documentsVerifiedByAdminName = documentsVerifiedByAdminName;
    }

    public String getDocumentReuploadReason() {
        return documentReuploadReason;
    }

    public void setDocumentReuploadReason(String documentReuploadReason) {
        this.documentReuploadReason = documentReuploadReason;
    }

    public boolean isOnboarded() {
        return onboarded;
    }

    public void setOnboarded(boolean onboarded) {
        this.onboarded = onboarded;
    }

    public Long getOnboardedGuardId() {
        return onboardedGuardId;
    }

    public void setOnboardedGuardId(Long onboardedGuardId) {
        this.onboardedGuardId = onboardedGuardId;
    }

    public String getOnboardedEmployeeId() {
        return onboardedEmployeeId;
    }

    public void setOnboardedEmployeeId(String onboardedEmployeeId) {
        this.onboardedEmployeeId = onboardedEmployeeId;
    }

    public LocalDateTime getOnboardedAt() {
        return onboardedAt;
    }

    public void setOnboardedAt(LocalDateTime onboardedAt) {
        this.onboardedAt = onboardedAt;
    }

    public List<ApplicationDocumentResponse> getDocuments() {
        return documents;
    }

    public void setDocuments(List<ApplicationDocumentResponse> documents) {
        this.documents = documents;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(LocalDateTime appliedAt) {
        this.appliedAt = appliedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
