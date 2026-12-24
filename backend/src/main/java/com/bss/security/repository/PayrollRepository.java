package com.bss.security.repository;

import com.bss.security.entity.Payroll;
import com.bss.security.entity.PayrollStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    boolean existsByGuardIdAndPayrollYearAndPayrollMonth(Long guardId, int payrollYear, int payrollMonth);

    Optional<Payroll> findByGuardIdAndPayrollYearAndPayrollMonth(Long guardId, int payrollYear, int payrollMonth);

    @Query("SELECT p FROM Payroll p " +
           "JOIN FETCH p.guard g " +
           "LEFT JOIN FETCH p.approvedByAdmin " +
           "LEFT JOIN FETCH p.paidByAdmin " +
           "WHERE p.id = :id")
    Optional<Payroll> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT p FROM Payroll p " +
           "JOIN FETCH p.guard g " +
           "LEFT JOIN FETCH p.approvedByAdmin " +
           "LEFT JOIN FETCH p.paidByAdmin " +
           "WHERE p.payrollYear = :year AND p.payrollMonth = :month " +
           "ORDER BY p.guardNameSnapshot ASC, p.id ASC")
    List<Payroll> findByPeriodWithDetails(@Param("year") int year, @Param("month") int month);

    @Query("SELECT COUNT(p) > 0 FROM Payroll p " +
           "WHERE p.guard.id = :guardId " +
           "AND p.status IN :statuses " +
           "AND ((p.payrollYear * 12 + p.payrollMonth) >= :startYm)")
    boolean existsLockedPayrollFromPeriod(
            @Param("guardId") Long guardId,
            @Param("statuses") List<PayrollStatus> statuses,
            @Param("startYm") int startYm);
}
