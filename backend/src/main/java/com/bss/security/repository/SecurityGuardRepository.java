package com.bss.security.repository;

import com.bss.security.entity.SecurityGuard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SecurityGuardRepository extends JpaRepository<SecurityGuard, Long> {

    boolean existsByEmployeeIdIgnoreCase(String employeeId);

    boolean existsByEmployeeIdIgnoreCaseAndIdNot(String employeeId, Long id);

    Optional<SecurityGuard> findByEmployeeIdIgnoreCase(String employeeId);

    @Query("SELECT g FROM SecurityGuard g LEFT JOIN FETCH g.supervisor LEFT JOIN FETCH g.sourceApplication ORDER BY g.createdAt DESC, g.id DESC")
    List<SecurityGuard> findAllWithSupervisorOrderByCreatedAtDesc();

    @Query("SELECT g FROM SecurityGuard g LEFT JOIN FETCH g.supervisor WHERE g.supervisor.id = :supervisorId ORDER BY g.fullName ASC, g.id ASC")
    List<SecurityGuard> findBySupervisorIdWithSupervisor(@Param("supervisorId") Long supervisorId);

    boolean existsBySourceApplicationId(Long applicationId);

    Optional<SecurityGuard> findBySourceApplicationId(Long applicationId);

    long countBySupervisorId(Long supervisorId);

    long countBySupervisorIdAndActiveTrue(Long supervisorId);
}
