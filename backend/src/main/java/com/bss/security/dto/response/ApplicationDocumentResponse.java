package com.bss.security.dto.response;

import com.bss.security.entity.ApplicationDocument;
import com.bss.security.entity.DocumentType;
import com.bss.security.entity.DocumentVerificationStatus;
import com.bss.security.entity.IdentityDocumentMethod;

import java.time.LocalDateTime;

public class ApplicationDocumentResponse {

    private Long id;
    private Long applicationId;
    private DocumentType documentType;
    private IdentityDocumentMethod identityMethod;
    private String alternativeDocumentLabel;
    private String originalFilename;
    private String mimeType;
    private Long fileSize;
    private boolean encrypted;
    private DocumentVerificationStatus verificationStatus;
    private String reuploadReason;
    private LocalDateTime uploadedAt;
    private LocalDateTime updatedAt;
    private LocalDateTime verifiedAt;
    private String verifiedByAdminName;

    public ApplicationDocumentResponse() {
    }

    public static ApplicationDocumentResponse fromEntity(ApplicationDocument doc) {
        if (doc == null) {
            return null;
        }
        ApplicationDocumentResponse dto = new ApplicationDocumentResponse();
        dto.setId(doc.getId());
        dto.setApplicationId(doc.getApplication() != null ? doc.getApplication().getId() : null);
        dto.setDocumentType(doc.getDocumentType());
        dto.setIdentityMethod(doc.getIdentityMethod());
        dto.setAlternativeDocumentLabel(doc.getAlternativeDocumentLabel());
        dto.setOriginalFilename(doc.getOriginalFilename());
        dto.setMimeType(doc.getMimeType());
        dto.setFileSize(doc.getFileSize());
        dto.setEncrypted(doc.isEncrypted());
        dto.setVerificationStatus(doc.getVerificationStatus());
        dto.setReuploadReason(doc.getReuploadReason());
        dto.setUploadedAt(doc.getUploadedAt());
        dto.setUpdatedAt(doc.getUpdatedAt());
        dto.setVerifiedAt(doc.getVerifiedAt());
        dto.setVerifiedByAdminName(doc.getVerifiedByAdmin() != null ? doc.getVerifiedByAdmin().getFullName() : null);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(DocumentType documentType) {
        this.documentType = documentType;
    }

    public IdentityDocumentMethod getIdentityMethod() {
        return identityMethod;
    }

    public void setIdentityMethod(IdentityDocumentMethod identityMethod) {
        this.identityMethod = identityMethod;
    }

    public String getAlternativeDocumentLabel() {
        return alternativeDocumentLabel;
    }

    public void setAlternativeDocumentLabel(String alternativeDocumentLabel) {
        this.alternativeDocumentLabel = alternativeDocumentLabel;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public boolean isEncrypted() {
        return encrypted;
    }

    public void setEncrypted(boolean encrypted) {
        this.encrypted = encrypted;
    }

    public DocumentVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(DocumentVerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public String getReuploadReason() {
        return reuploadReason;
    }

    public void setReuploadReason(String reuploadReason) {
        this.reuploadReason = reuploadReason;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public String getVerifiedByAdminName() {
        return verifiedByAdminName;
    }

    public void setVerifiedByAdminName(String verifiedByAdminName) {
        this.verifiedByAdminName = verifiedByAdminName;
    }
}
