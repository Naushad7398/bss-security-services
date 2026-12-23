package com.bss.security.repository;

import com.bss.security.entity.DocumentAccessAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentAccessAuditRepository extends JpaRepository<DocumentAccessAudit, Long> {

    List<DocumentAccessAudit> findByApplicationIdOrderByAccessedAtDesc(Long applicationId);
}
