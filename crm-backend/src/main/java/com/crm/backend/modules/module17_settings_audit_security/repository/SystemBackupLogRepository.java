package com.crm.backend.modules.module17_settings_audit_security.repository;

import com.crm.backend.modules.module17_settings_audit_security.entity.SystemBackupLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface SystemBackupLogRepository extends JpaRepository<SystemBackupLog, Long> {

    @Query(
            value = """
                    SELECT b FROM SystemBackupLog b
                    LEFT JOIN FETCH b.triggeredBy
                    ORDER BY b.createdAt DESC
                    """,
            countQuery = "SELECT COUNT(b) FROM SystemBackupLog b"
    )
    Page<SystemBackupLog> findAllWithDetails(Pageable pageable);
}