package com.crm.backend.modules.module10_communication_webhooks.entity;

public enum WebhookProcessingStatus {
    PROCESSED,
    DUPLICATE_IGNORED,
    REJECTED_SIGNATURE,
    FAILED
}
