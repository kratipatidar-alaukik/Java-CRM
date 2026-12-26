package com.crm.backend.modules.module10_communication_webhooks.entity;

import com.crm.backend.common.entity.BaseEntity;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "communication_messages")
public class CommunicationMessage extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 30)
    private CommunicationChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 20)
    private MessageDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeliveryStatus status;

    @Column(name = "recipient_address", nullable = false, length = 180)
    private String recipientAddress;

    @Column(name = "sender_address", length = 180)
    private String senderAddress;

    @Column(name = "subject", length = 255)
    private String subject;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "provider_message_id", length = 140, unique = true)
    private String providerMessageId;

    @Column(name = "idempotency_key", length = 140, unique = true)
    private String idempotencyKey;

    @Column(name = "webhook_signature_valid")
    private Boolean webhookSignatureValid;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contact_id")
    private Contact contact;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_id")
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deal_id")
    private Deal deal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_id")
    private User assignedTo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sent_by_id")
    private User sentBy;

    @Column(name = "dispatched_at")
    private Instant dispatchedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "read_at")
    private Instant readAt;
}
