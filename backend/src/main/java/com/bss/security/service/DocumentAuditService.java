package com.bss.security.service;

import com.bss.security.entity.*;
import com.bss.security.repository.ApplicationDocumentRepository;
import com.bss.security.repository.ApplicationRepository;
import com.bss.security.repository.DocumentAccessAuditRepository;
import com.bss.security.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentAuditService {

    private final DocumentAccessAuditRepository auditRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationDocumentRepository documentRepository;

    public DocumentAuditService(DocumentAccessAuditRepository auditRepository,
                                ApplicationRepository applicationRepository,
                                ApplicationDocumentRepository documentRepository) {
        this.auditRepository = auditRepository;
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void recordAudit(Application application,
                            ApplicationDocument document,
                            DocumentType documentType,
                            UserPrincipal actor,
                            DocumentAuditAction action,
                            String outcome,
                            String ipAddress,
                            String userAgent) {
        saveAuditEntry(application, document, documentType, actor, action, outcome, ipAddress, userAgent);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordDeniedAudit(Long applicationId,
                                  Long documentId,
                                  DocumentType documentType,
                                  UserPrincipal actor,
                                  DocumentAuditAction action,
                                  String ipAddress,
                                  String userAgent) {
        Application appRef = applicationRepository.getReferenceById(applicationId);
        ApplicationDocument docRef = documentId != null ? documentRepository.getReferenceById(documentId) : null;
        saveAuditEntry(appRef, docRef, documentType, actor, action, "DENIED", ipAddress, userAgent);
    }

    private void saveAuditEntry(Application application,
                                ApplicationDocument document,
                                DocumentType documentType,
                                UserPrincipal actor,
                                DocumentAuditAction action,
                                String outcome,
                                String ipAddress,
                                String userAgent) {
        Long userId = actor != null ? actor.getId() : null;
        String role = actor != null && actor.getAuthorities() != null && !actor.getAuthorities().isEmpty()
                ? actor.getAuthorities().iterator().next().getAuthority()
                : "SYSTEM";

        DocumentAccessAudit audit = new DocumentAccessAudit(
                application,
                document,
                documentType,
                userId,
                role,
                action,
                outcome,
                ipAddress,
                userAgent
        );
        auditRepository.save(audit);
    }
}
