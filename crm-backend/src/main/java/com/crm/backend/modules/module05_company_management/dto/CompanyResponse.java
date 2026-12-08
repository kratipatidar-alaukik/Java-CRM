package com.crm.backend.modules.module05_company_management.dto;

import com.crm.backend.modules.module05_company_management.entity.CompanySize;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CompanyResponse {

    private final Long id;
    private final String name;
    private final String industry;
    private final String website;
    private final String email;
    private final String phone;
    private final String address;
    private final String city;
    private final String country;
    private final CompanySize companySize;
    private final String businessDetails;
    private final Long ownerId;
    private final String ownerName;
    private final Boolean isActive;
    private final Instant createdAt;
    private final Instant updatedAt;
}