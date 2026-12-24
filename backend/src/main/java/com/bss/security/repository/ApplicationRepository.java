package com.bss.security.repository;

import com.bss.security.entity.Application;
import com.bss.security.entity.ApplicationStatus;
import com.bss.security.entity.DocumentVerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByUserIdAndJobId(Long userId, Long jobId);

    List<Application> findByUserId(Long userId);

    @Query("SELECT DISTINCT a FROM Application a " +
           "JOIN FETCH a.job j " +
           "JOIN FETCH a.user u " +
           "LEFT JOIN FETCH a.onboardedGuard og " +
           "LEFT JOIN FETCH a.documentsVerifiedByAdmin dva " +
           "WHERE u.id = :userId " +
           "ORDER BY a.appliedAt DESC, a.id DESC")
    List<Application> findByUserIdOrderByAppliedAtDesc(@Param("userId") Long userId);

    Optional<Application> findByIdAndUserId(Long id, Long userId);

    @Query("SELECT a FROM Application a " +
           "JOIN FETCH a.job j " +
           "JOIN FETCH a.user u " +
           "LEFT JOIN FETCH a.onboardedGuard og " +
           "LEFT JOIN FETCH a.reviewedByAdmin rba " +
           "LEFT JOIN FETCH a.documentsVerifiedByAdmin dva " +
           "WHERE a.id = :id")
    Optional<Application> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT DISTINCT a FROM Application a " +
           "JOIN FETCH a.job j " +
           "JOIN FETCH a.user u " +
           "LEFT JOIN FETCH a.onboardedGuard og " +
           "LEFT JOIN FETCH a.reviewedByAdmin rba " +
           "LEFT JOIN FETCH a.documentsVerifiedByAdmin dva " +
           "ORDER BY a.appliedAt DESC, a.id DESC")
    List<Application> findAllByOrderByAppliedAtDesc();

    @Query("SELECT DISTINCT a FROM Application a " +
           "JOIN FETCH a.job j " +
           "JOIN FETCH a.user u " +
           "LEFT JOIN FETCH a.onboardedGuard og " +
           "LEFT JOIN FETCH a.documentsVerifiedByAdmin dva " +
           "WHERE a.status = :status " +
           "ORDER BY a.documentsSubmittedAt DESC NULLS LAST, a.appliedAt DESC")
    List<Application> findByStatusWithDetails(@Param("status") ApplicationStatus status);

    @Query("SELECT DISTINCT a FROM Application a " +
           "JOIN FETCH a.job j " +
           "JOIN FETCH a.user u " +
           "WHERE a.status = com.bss.security.entity.ApplicationStatus.REJECTED " +
           "AND a.futureRecruitmentConsent = true " +
           "AND a.consentWithdrawn = false " +
           "AND (a.retentionExpiresAt IS NULL OR a.retentionExpiresAt > :now) " +
           "ORDER BY a.appliedAt DESC")
    List<Application> findActiveFutureCandidates(@Param("now") LocalDateTime now);

    @Query("SELECT a FROM Application a WHERE a.status = com.bss.security.entity.ApplicationStatus.REJECTED " +
           "AND a.retentionExpiresAt IS NOT NULL AND a.retentionExpiresAt <= :now")
    List<Application> findExpiredRejectedApplications(@Param("now") LocalDateTime now);

    List<Application> findByJobIdOrderByAppliedAtDesc(Long jobId);

    List<Application> findByStatusOrderByAppliedAtDesc(ApplicationStatus status);

    long countByStatus(ApplicationStatus status);

    long countByStatusAndDocumentVerificationStatus(ApplicationStatus status, DocumentVerificationStatus docStatus);
}
