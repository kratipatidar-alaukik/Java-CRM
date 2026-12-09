package com.crm.backend.modules.module04_contact_management.service;

import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class ContactActivityService {

    public long getDealCount(Long contactId) {
        return 0L;
    }

    public long getActivityCount(Long contactId) {
        return 0L;
    }

    public Map<String, Object> getLinkedEntitiesSummary(Long contactId) {
        return Map.of(
                "contactId", contactId,
                "dealCount", getDealCount(contactId),
                "activityCount", getActivityCount(contactId),
                "taskCount", 0L,
                "meetingCount", 0L
        );
    }
}