package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.entity.Application;
import com.bss.security.entity.ApplicationDocument;
import com.bss.security.entity.DocumentAuditAction;
import com.bss.security.repository.ApplicationDocumentRepository;
import com.bss.security.repository.ApplicationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DataRetentionService {

    private static final Logger logger = LoggerFactory.getLogger(DataRetentionService.class);

    private final ApplicationRepository applicationRepository;
    private final ApplicationDocumentRepository documentRepository;
    private final FileStorageService fileStorageService;
    private final DocumentAuditService auditService;
    private final Clock clock;

    public DataRetentionService(ApplicationRepository applicationRepository,
                                ApplicationDocumentRepository documentRepository,
                                FileStorageService fileStorageService,
                                DocumentAuditService auditService,
                                Clock attendanceClock) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
        this.clock = attendanceClock;
    }

    @Scheduled(cron = "0 30 2 * * *", zone = "Asia/Kolkata")
    @Transactional
    public int purgeExpiredRejectedApplicationData() {
        LocalDateTime now = LocalDateTime.now(clock.withZone(TimeConfig.IST_ZONE));
        List<Application> expired = applicationRepository.findExpiredRejectedApplications(now);
        int cleaned = 0;

        for (Application app : expired) {
            boolean modified = false;

            if (app.isFutureRecruitmentConsent() && !app.isConsentWithdrawn()) {
                app.setFutureRecruitmentConsent(false);
                app.setConsentWithdrawn(true);
                app.setConsentWithdrawnAt(now);
                modified = true;
            }

            if (StringUtils.hasText(app.getPhotoPath())) {
                fileStorageService.deleteCandidatePhoto(app.getPhotoPath());
                app.setPhotoPath(null);
                auditService.recordAudit(
                        app, null, null, null,
                        DocumentAuditAction.PHOTO_DELETE, "SUCCESS", "SYSTEM", "DataRetentionService");
                modified = true;
            }

            List<ApplicationDocument> docs = documentRepository.findByApplicationIdWithAdmin(app.getId());
            for (ApplicationDocument doc : docs) {
                fileStorageService.deleteVerificationDocument(doc.getStorageReference());
                auditService.recordAudit(
                        app, null, doc.getDocumentType(), null,
                        DocumentAuditAction.DELETE, "SUCCESS", "SYSTEM", "DataRetentionService");
                documentRepository.delete(doc);
                modified = true;
            }

            if (modified) {
                applicationRepository.save(app);
                cleaned++;
            }
        }

        if (cleaned > 0) {
            logger.info("Data retention cleanup completed for {} expired rejected applications.", cleaned);
        }
        return cleaned;
    }
}
