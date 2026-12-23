package com.bss.security.repository;

import com.bss.security.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findTopByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    @Query("SELECT t FROM PasswordResetToken t " +
           "JOIN FETCH t.user u " +
           "WHERE t.resetTokenHash = :tokenHash")
    Optional<PasswordResetToken> findByResetTokenHashWithUser(@Param("tokenHash") String tokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE PasswordResetToken t " +
           "SET t.invalidated = true, t.updatedAt = :now " +
           "WHERE t.user.id = :userId AND t.invalidated = false")
    int invalidateAllActiveForUser(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE PasswordResetToken t " +
           "SET t.used = true, t.usedAt = :now, t.invalidated = true, t.updatedAt = :now " +
           "WHERE t.resetTokenHash = :tokenHash " +
           "AND t.verified = true " +
           "AND t.used = false " +
           "AND t.invalidated = false " +
           "AND t.purpose = 'PASSWORD_RESET' " +
           "AND t.resetTokenExpiresAt > :now")
    int consumeValidResetToken(@Param("tokenHash") String tokenHash, @Param("now") LocalDateTime now);

    @Modifying
    @Query("DELETE FROM PasswordResetToken t " +
           "WHERE (t.otpExpiresAt < :cutoff AND t.verified = false) " +
           "OR (t.resetTokenExpiresAt IS NOT NULL AND t.resetTokenExpiresAt < :cutoff) " +
           "OR (t.used = true AND t.updatedAt < :cutoff) " +
           "OR (t.invalidated = true AND t.updatedAt < :cutoff)")
    int deleteExpiredOrCompletedTokens(@Param("cutoff") LocalDateTime cutoff);
}
