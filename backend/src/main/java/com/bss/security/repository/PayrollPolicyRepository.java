package com.bss.security.repository;

import com.bss.security.entity.PayrollPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PayrollPolicyRepository extends JpaRepository<PayrollPolicy, Long> {

    Optional<PayrollPolicy> findTopByOrderByIdAsc();
}
