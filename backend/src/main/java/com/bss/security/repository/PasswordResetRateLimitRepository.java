package com.bss.security.repository;

import com.bss.security.entity.PasswordResetRateLimit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PasswordResetRateLimitRepository extends JpaRepository<PasswordResetRateLimit, Long> {

    Optional<PasswordResetRateLimit> findByScopeKey(String scopeKey);

    @Modifying
    @Query("DELETE FROM PasswordResetRateLimit r WHERE r.windowStart < :cutoff AND (r.blockedUntil IS NULL OR r.blockedUntil < :now)")
    int deleteStaleWindows(@Param("cutoff") LocalDateTime cutoff, @Param("now") LocalDateTime now);
}
