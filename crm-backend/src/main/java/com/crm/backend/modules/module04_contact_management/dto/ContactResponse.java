package com.crm.backend.modules.module04_contact_management.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ContactResponse {

    private final Long id;
    private final String firstName;
    private final String lastName;
    private final String fullName;
    private final String email;
    private final String phone;
    private final String designation;
    private final Long companyId;
    private final String companyName;
    private final String notes;
    private final Long ownerId;
    private final String ownerName;
    private final Long createdById;
    private final String createdByName;
    private final Boolean isArchived;
    private final long dealCount;
    private final long activityCount;
    private final Instant createdAt;
    private final Instant updatedAt;
}