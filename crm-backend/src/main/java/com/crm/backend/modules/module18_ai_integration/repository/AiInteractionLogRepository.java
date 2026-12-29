package com.crm.backend.modules.module18_ai_integration.repository;

import com.crm.backend.modules.module18_ai_integration.entity.AiInteractionLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AiInteractionLogRepository extends JpaRepository<AiInteractionLog, Long> {

    List<AiInteractionLog> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}
