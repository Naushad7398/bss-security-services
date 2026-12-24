package com.bss.security.dto.response;

import com.bss.security.entity.Application;

import java.time.LocalDateTime;

/**
 * Privacy-minimized DTO for future recruitment outreach.
 * Intentionally excludes photographs and identity documents.
 */
public class FutureCandidateResponse {

    private Long applicationId;
    private String candidateName;
    private String phone;
    private String email;
    private String previouslyAppliedPosition;
    private String department;
    private LocalDateTime applicationDate;
    private String rejectionReason;
    private LocalDateTime futureContactedAt;
    private String futureContactNotes;
    private LocalDateTime retentionExpiresAt;

    public FutureCandidateResponse() {
    }

    public static FutureCandidateResponse fromEntity(Application application) {
        FutureCandidateResponse dto = new FutureCandidateResponse();
        dto.setApplicationId(application.getId());
        dto.setCandidateName(application.getFullName());
        dto.setPhone(application.getPhone());
        dto.setEmail(application.getEmail());
        dto.setPreviouslyAppliedPosition(application.getJob() != null ? application.getJob().getTitle() : null);
        dto.setDepartment(application.getJob() != null ? application.getJob().getDepartment() : null);
        dto.setApplicationDate(application.getAppliedAt());
        dto.setRejectionReason(application.getRejectionReason());
        dto.setFutureContactedAt(application.getFutureContactedAt());
        dto.setFutureContactNotes(application.getFutureContactNotes());
        dto.setRetentionExpiresAt(application.getRetentionExpiresAt());
        return dto;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getCandidateName() {
        return candidateName;
    }

    public void setCandidateName(String candidateName) {
        this.candidateName = candidateName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPreviouslyAppliedPosition() {
        return previouslyAppliedPosition;
    }

    public void setPreviouslyAppliedPosition(String previouslyAppliedPosition) {
        this.previouslyAppliedPosition = previouslyAppliedPosition;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public LocalDateTime getApplicationDate() {
        return applicationDate;
    }

    public void setApplicationDate(LocalDateTime applicationDate) {
        this.applicationDate = applicationDate;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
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

    public LocalDateTime getRetentionExpiresAt() {
        return retentionExpiresAt;
    }

    public void setRetentionExpiresAt(LocalDateTime retentionExpiresAt) {
        this.retentionExpiresAt = retentionExpiresAt;
    }
}
