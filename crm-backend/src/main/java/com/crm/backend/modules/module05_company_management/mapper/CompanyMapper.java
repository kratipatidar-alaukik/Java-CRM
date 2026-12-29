package com.crm.backend.modules.module05_company_management.mapper;

import com.crm.backend.modules.module05_company_management.dto.CompanyResponse;
import com.crm.backend.modules.module05_company_management.dto.CompanySummaryResponse;
import com.crm.backend.modules.module05_company_management.entity.Company;
import org.springframework.stereotype.Component;

@Component
public class CompanyMapper {

    public CompanyResponse toResponse(Company company) {
        if (company == null) {
            return null;
        }

        return CompanyResponse.builder()
                .id(company.getId())
                .name(company.getName())
                .industry(company.getIndustry())
                .website(company.getWebsite())
                .email(company.getEmail())
                .phone(company.getPhone())
                .address(company.getAddress())
                .city(company.getCity())
                .country(company.getCountry())
                .companySize(company.getCompanySize())
                .businessDetails(company.getBusinessDetails())
                .ownerId(company.getOwner() != null ? company.getOwner().getId() : null)
                .ownerName(company.getOwner() != null ? company.getOwner().getFullName() : null)
                .isActive(company.getIsActive())
                .createdAt(company.getCreatedAt())
                .updatedAt(company.getUpdatedAt())
                .build();
    }

    public CompanySummaryResponse toSummaryResponse(Company company) {
        if (company == null) {
            return null;
        }
        return CompanySummaryResponse.builder()
                .id(company.getId())
                .name(company.getName())
                .industry(company.getIndustry())
                .build();
    }
}