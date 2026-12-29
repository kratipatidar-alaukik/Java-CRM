package com.crm.backend.modules.module17_settings_audit_security.repository;

import com.crm.backend.modules.module17_settings_audit_security.entity.SecurityPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SecurityPolicyRepository extends JpaRepository<SecurityPolicy, Long> {

    @Query("""
            SELECT sp FROM SecurityPolicy sp
            LEFT JOIN FETCH sp.updatedBy
            ORDER BY sp.id ASC
            """)
    Optional<SecurityPolicy> findFirstWithDetails();
}