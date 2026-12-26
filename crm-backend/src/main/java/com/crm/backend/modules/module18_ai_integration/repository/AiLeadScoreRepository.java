package com.crm.backend.modules.module18_ai_integration.repository;

import com.crm.backend.modules.module18_ai_integration.entity.AiLeadScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AiLeadScoreRepository extends JpaRepository<AiLeadScore, Long> {

    Optional<AiLeadScore> findByLeadId(Long leadId);
}
