package com.crm.backend.modules.module03_lead_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module03_lead_management.dto.LeadConvertRequest;
import com.crm.backend.modules.module03_lead_management.dto.LeadResponse;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module03_lead_management.mapper.LeadMapper;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module05_company_management.entity.Company;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class LeadConversionService {

    private final LeadRepository leadRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final LeadService leadService;
    private final LeadMapper leadMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public LeadResponse convertLead(
            Long leadId,
            LeadConvertRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Lead lead = leadRepository.findByIdWithDetails(leadId)
                .orElseThrow(() -> CrmException.notFound("Lead not found with id: " + leadId));

        leadService.assertCanAccessLead(actor, lead);

        if (Boolean.TRUE.equals(lead.getIsArchived())) {
            throw CrmException.badRequest("Cannot convert an archived lead");
        }
        if (lead.getStatus() == LeadStatus.CONVERTED) {
            throw CrmException.badRequest("Lead is already converted");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        Company company = resolveOrCreateCompany(lead, request, actorUser);

        lead.setConvertedCompany(company);
        lead.setStatus(LeadStatus.CONVERTED);
        lead.setConvertedAt(Instant.now());

        Lead saved = leadRepository.save(lead);

        auditLogService.log(
                actorUser,
                "LEAD_CONVERTED",
                "Lead",
                saved.getId(),
                "{\"companyId\":" + company.getId() + "}",
                ipAddress
        );

        return leadMapper.toResponse(saved);
    }

    private Company resolveOrCreateCompany(Lead lead, LeadConvertRequest request, User actorUser) {
        if (request.getExistingCompanyId() != null) {
            return companyRepository.findById(request.getExistingCompanyId())
                    .orElseThrow(() -> CrmException.notFound(
                            "Company not found with id: " + request.getExistingCompanyId()
                    ));
        }

        String companyName = (request.getCompanyName() != null && !request.getCompanyName().isBlank())
                ? request.getCompanyName().trim()
                : (lead.getCompanyName() != null && !lead.getCompanyName().isBlank()
                        ? lead.getCompanyName().trim()
                        : lead.getFullName() + " Company");

        if (companyRepository.existsByNameIgnoreCase(companyName)) {
            throw CrmException.conflict(
                    "Company '" + companyName + "' already exists. Pass existingCompanyId to link it."
            );
        }

        Company company = new Company();
        company.setName(companyName);
        company.setIndustry(request.getIndustry() != null ? request.getIndustry().trim() : null);
        company.setEmail(lead.getEmail());
        company.setPhone(lead.getPhone());
        company.setOwner(lead.getAssignedTo() != null ? lead.getAssignedTo() : actorUser);
        company.setIsActive(true);

        return companyRepository.save(company);
    }
}