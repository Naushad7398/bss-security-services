package com.bss.security.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "applications",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_job_application", columnNames = {"user_id", "job_id"})
    }
)
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String phone;

    @Column
    private String education;

    @Column
    private String experience;

    @Column(columnDefinition = "TEXT")
    private String skills;

    @Column(columnDefinition = "TEXT")
    private String coverLetter;

    @Column
    private String resumePath;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(name = "height_feet")
    private Integer heightFeet;

    @Column(name = "height_inches")
    private Integer heightInches;

    @Column(name = "photo_path", length = 500)
    private String photoPath;

    @Column(name = "declaration_accepted", nullable = false)
    private boolean declarationAccepted = false;

    @Column(name = "future_recruitment_consent", nullable = false)
    private boolean futureRecruitmentConsent = false;

    @Column(name = "consent_withdrawn", nullable = false)
    private boolean consentWithdrawn = false;

    @Column(name = "consent_withdrawn_at")
    private LocalDateTime consentWithdrawnAt;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_admin_id")
    private User reviewedByAdmin;

    @Column(name = "future_contacted_at")
    private LocalDateTime futureContactedAt;

    @Column(name = "future_contact_notes", columnDefinition = "TEXT")
    private String futureContactNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_verification_status", nullable = false, length = 32)
    private DocumentVerificationStatus documentVerificationStatus = DocumentVerificationStatus.NOT_SUBMITTED;

    @Column(name = "documents_submitted_at")
    private LocalDateTime documentsSubmittedAt;

    @Column(name = "documents_verified_at")
    private LocalDateTime documentsVerifiedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "documents_verified_by_admin_id")
    private User documentsVerifiedByAdmin;

    @Column(name = "document_reupload_reason", columnDefinition = "TEXT")
    private String documentReuploadReason;

    @Column(name = "retention_expires_at")
    private LocalDateTime retentionExpiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    @OneToOne(mappedBy = "sourceApplication", fetch = FetchType.LAZY)
    private SecurityGuard onboardedGuard;

    @OneToMany(mappedBy = "application", fetch = FetchType.LAZY)
    private java.util.List<ApplicationDocument> documents = new java.util.ArrayList<>();

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime appliedAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public Application() {
    }

    public Application(Job job, User user, String fullName, String email, String phone,
                       String education, String experience, String skills, String coverLetter,
                       String resumePath, ApplicationStatus status) {
        this.job = job;
        this.user = user;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.education = education;
        this.experience = experience;
        this.skills = skills;
        this.coverLetter = coverLetter;
        this.resumePath = resumePath;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Job getJob() {
        return job;
    }

    public void setJob(Job job) {
        this.job = job;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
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

    public String getResumePath() {
        return resumePath;
    }

    public void setResumePath(String resumePath) {
        this.resumePath = resumePath;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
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

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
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

    public User getReviewedByAdmin() {
        return reviewedByAdmin;
    }

    public void setReviewedByAdmin(User reviewedByAdmin) {
        this.reviewedByAdmin = reviewedByAdmin;
    }

    public LocalDateTime getFutureContactedAt() {
        return futureContactedAt;
    }

    public void setFutureContactedAt(LocalDateTime futureContactedAt) {
        this.futureContactedAt = futureContactedAt;
    }

    public String getFutureContactNotes() {
        return futureContactNotes;
    }

    public void setFutureContactNotes(String futureContactNotes) {
        this.futureContactNotes = futureContactNotes;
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

    public User getDocumentsVerifiedByAdmin() {
        return documentsVerifiedByAdmin;
    }

    public void setDocumentsVerifiedByAdmin(User documentsVerifiedByAdmin) {
        this.documentsVerifiedByAdmin = documentsVerifiedByAdmin;
    }

    public String getDocumentReuploadReason() {
        return documentReuploadReason;
    }

    public void setDocumentReuploadReason(String documentReuploadReason) {
        this.documentReuploadReason = documentReuploadReason;
    }

    public LocalDateTime getRetentionExpiresAt() {
        return retentionExpiresAt;
    }

    public void setRetentionExpiresAt(LocalDateTime retentionExpiresAt) {
        this.retentionExpiresAt = retentionExpiresAt;
    }

    public SecurityGuard getOnboardedGuard() {
        return onboardedGuard;
    }

    public void setOnboardedGuard(SecurityGuard onboardedGuard) {
        this.onboardedGuard = onboardedGuard;
    }

    public java.util.List<ApplicationDocument> getDocuments() {
        return documents;
    }

    public void setDocuments(java.util.List<ApplicationDocument> documents) {
        this.documents = documents;
    }
}
