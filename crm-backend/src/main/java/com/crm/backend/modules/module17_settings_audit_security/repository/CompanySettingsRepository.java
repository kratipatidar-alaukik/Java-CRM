package com.crm.backend.modules.module17_settings_audit_security.repository;

import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CompanySettingsRepository extends JpaRepository<CompanySettings, Long> {

    @Query("""
            SELECT cs FROM CompanySettings cs
            LEFT JOIN FETCH cs.updatedBy
            ORDER BY cs.id ASC
            """)
    Optional<CompanySettings> findFirstWithDetails();
}