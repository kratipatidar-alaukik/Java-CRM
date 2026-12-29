package com.crm.backend.modules.module10_communication_webhooks.repository;

import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationWebhookLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommunicationWebhookLogRepository extends JpaRepository<CommunicationWebhookLog, Long> {

    boolean existsByExternalEventId(String externalEventId);

    Page<CommunicationWebhookLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
