package com.bss.security.repository;

import com.bss.security.entity.ApplicationDocument;
import com.bss.security.entity.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationDocumentRepository extends JpaRepository<ApplicationDocument, Long> {

    @Query("SELECT d FROM ApplicationDocument d LEFT JOIN FETCH d.verifiedByAdmin WHERE d.application.id = :applicationId ORDER BY d.id ASC")
    List<ApplicationDocument> findByApplicationIdWithAdmin(@Param("applicationId") Long applicationId);

    Optional<ApplicationDocument> findByApplicationIdAndDocumentType(Long applicationId, DocumentType documentType);

    @Query("SELECT d FROM ApplicationDocument d JOIN FETCH d.application a JOIN FETCH a.user u LEFT JOIN FETCH d.verifiedByAdmin WHERE d.id = :id")
    Optional<ApplicationDocument> findByIdWithApplication(@Param("id") Long id);

    @Query("SELECT d FROM ApplicationDocument d LEFT JOIN FETCH d.verifiedByAdmin WHERE d.application.id IN :applicationIds")
    List<ApplicationDocument> findByApplicationIdIn(@Param("applicationIds") List<Long> applicationIds);
}
