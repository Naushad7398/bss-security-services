package com.bss.security.repository;

import com.bss.security.entity.EmployeeSalary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeSalaryRepository extends JpaRepository<EmployeeSalary, Long> {

    List<EmployeeSalary> findByGuardIdOrderByEffectiveFromDescIdDesc(Long guardId);

    Optional<EmployeeSalary> findByGuardIdAndEffectiveFrom(Long guardId, LocalDate effectiveFrom);

    @Query("SELECT es FROM EmployeeSalary es " +
           "JOIN FETCH es.guard g " +
           "LEFT JOIN FETCH es.createdByAdmin " +
           "ORDER BY es.effectiveFrom DESC, es.id DESC")
    List<EmployeeSalary> findAllWithGuardOrderByEffectiveFromDesc();

    @Query("SELECT es FROM EmployeeSalary es " +
           "JOIN FETCH es.guard g " +
           "LEFT JOIN FETCH es.createdByAdmin " +
           "WHERE g.id = :guardId " +
           "ORDER BY es.effectiveFrom DESC, es.id DESC")
    List<EmployeeSalary> findHistoryByGuardIdWithDetails(@Param("guardId") Long guardId);

    @Query("SELECT es FROM EmployeeSalary es " +
           "WHERE es.guard.id = :guardId " +
           "AND es.effectiveFrom <= :periodEnd " +
           "AND (es.effectiveTo IS NULL OR es.effectiveTo >= :periodStart) " +
           "ORDER BY es.effectiveFrom DESC, es.id DESC")
    List<EmployeeSalary> findApplicableSalariesForPeriod(
            @Param("guardId") Long guardId,
            @Param("periodStart") LocalDate periodStart,
            @Param("periodEnd") LocalDate periodEnd);

    @Query("SELECT es FROM EmployeeSalary es " +
           "WHERE es.guard.id = :guardId " +
           "AND es.effectiveFrom <= :asOfDate " +
           "ORDER BY es.effectiveFrom DESC, es.id DESC")
    List<EmployeeSalary> findLatestEffectiveUpToDate(
            @Param("guardId") Long guardId,
            @Param("asOfDate") LocalDate asOfDate);
}
