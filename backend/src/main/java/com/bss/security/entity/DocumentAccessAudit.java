package com.bss.security.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "document_access_audits",
    indexes = {
        @Index(name = "idx_doc_audit_application_id", columnList = "application_id"),
        @Index(name = "idx_doc_audit_accessed_at", columnList = "accessed_at")
    }
)
public class DocumentAccessAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private ApplicationDocument document;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", length = 40)
    private DocumentType documentType;

    @Column(name = "accessed_by_user_id")
    private Long accessedByUserId;

    @Column(name = "accessed_by_role", nullable = false, length = 32)
    private String accessedByRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 40)
    private DocumentAuditAction action;

    @Column(name = "outcome", nullable = false, length = 20)
    private String outcome;

    @Column(name = "ip_address", length = 100)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @CreationTimestamp
    @Column(name = "accessed_at", nullable = false, updatable = false)
    private LocalDateTime accessedAt;

    public DocumentAccessAudit() {
    }

    public DocumentAccessAudit(Application application, ApplicationDocument document, DocumentType documentType,
                               Long accessedByUserId, String accessedByRole, DocumentAuditAction action,
                               String outcome, String ipAddress, String userAgent) {
        this.application = application;
        this.document = document;
        this.documentType = documentType;
        this.accessedByUserId = accessedByUserId;
        this.accessedByRole = accessedByRole;
        this.action = action;
        this.outcome = outcome;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Application getApplication() {
        return application;
    }

    public void setApplication(Application application) {
        this.application = application;
    }

    public ApplicationDocument getDocument() {
        return document;
    }

    public void setDocument(ApplicationDocument document) {
        this.document = document;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(DocumentType documentType) {
        this.documentType = documentType;
    }

    public Long getAccessedByUserId() {
        return accessedByUserId;
    }

    public void setAccessedByUserId(Long accessedByUserId) {
        this.accessedByUserId = accessedByUserId;
    }

    public String getAccessedByRole() {
        return accessedByRole;
    }

    public void setAccessedByRole(String accessedByRole) {
        this.accessedByRole = accessedByRole;
    }

    public DocumentAuditAction getAction() {
        return action;
    }

    public void setAction(DocumentAuditAction action) {
        this.action = action;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public LocalDateTime getAccessedAt() {
        return accessedAt;
    }

    public void setAccessedAt(LocalDateTime accessedAt) {
        this.accessedAt = accessedAt;
    }
}
