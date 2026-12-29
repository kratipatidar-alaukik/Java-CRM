package com.crm.backend.modules.module04_contact_management.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ContactSummaryResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phone;
    private final Long companyId;
    private final String companyName;
}