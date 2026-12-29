package com.crm.backend.modules.module05_company_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module05_company_management.dto.CompanyRequest;
import com.crm.backend.modules.module05_company_management.dto.CompanyResponse;
import com.crm.backend.modules.module05_company_management.dto.CompanySummaryResponse;
import com.crm.backend.modules.module05_company_management.entity.Company;
import com.crm.backend.modules.module05_company_management.entity.CompanySize;
import com.crm.backend.modules.module05_company_management.mapper.CompanyMapper;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final CompanyMapper companyMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public CompanyResponse createCompany(CompanyRequest request, CustomUserDetails actor, String ipAddress) {
        String name = request.getName().trim();
        if (companyRepository.existsByNameIgnoreCase(name)) {
            throw CrmException.conflict("A company with name '" + name + "' already exists");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User owner = resolveOwner(request.getOwnerId(), actorUser);

        Company company = new Company();
        applyRequest(company, request, name, owner);
        company.setIsActive(true);

        Company saved = companyRepository.save(company);

        auditLogService.log(
                actorUser,
                "COMPANY_CREATED",
                "Company",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\"}",
                ipAddress
        );

        return companyMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CompanyResponse> listCompanies(
            String search,
            String industry,
            CompanySize companySize,
            Boolean activeOnly,
            Long ownerId,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long effectiveOwnerId = ownerId;
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            effectiveOwnerId = actor.getId();
        }

        String normalizedSearch = trimOrNull(search);
        String normalizedIndustry = trimOrNull(industry);
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Page<CompanyResponse> page = companyRepository
                .searchCompanies(normalizedSearch, normalizedIndustry, companySize, activeOnly, effectiveOwnerId, excludeSuperAdmin, pageable)
                .map(companyMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public List<CompanySummaryResponse> listDropdown() {
        return companyRepository.findByIsActiveTrueOrderByNameAsc().stream()
                .map(companyMapper::toSummaryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CompanyResponse getCompanyById(Long id, CustomUserDetails actor) {
        Company company = companyRepository.findByIdWithOwner(id)
                .orElseThrow(() -> CrmException.notFound("Company not found with id: " + id));
        assertCanAccessCompany(actor, company);
        return companyMapper.toResponse(company);
    }

    @Transactional
    public CompanyResponse updateCompany(
            Long id,
            CompanyRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Company company = companyRepository.findByIdWithOwner(id)
                .orElseThrow(() -> CrmException.notFound("Company not found with id: " + id));
        assertCanAccessCompany(actor, company);

        String name = request.getName().trim();
        if (companyRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw CrmException.conflict("A company with name '" + name + "' already exists");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User owner = request.getOwnerId() != null
                ? resolveOwner(request.getOwnerId(), actorUser)
                : company.getOwner();

        applyRequest(company, request, name, owner);
        Company saved = companyRepository.save(company);

        auditLogService.log(
                actorUser,
                "COMPANY_UPDATED",
                "Company",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\"}",
                ipAddress
        );

        return companyMapper.toResponse(saved);
    }

    @Transactional
    public CompanyResponse archiveCompany(Long id, boolean archive, CustomUserDetails actor, String ipAddress) {
        Company company = companyRepository.findByIdWithOwner(id)
                .orElseThrow(() -> CrmException.notFound("Company not found with id: " + id));

        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            throw CrmException.forbidden("Employees cannot archive or restore companies");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        company.setIsActive(!archive);
        Company saved = companyRepository.save(company);

        auditLogService.log(
                actorUser,
                archive ? "COMPANY_ARCHIVED" : "COMPANY_RESTORED",
                "Company",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\"}",
                ipAddress
        );

        return companyMapper.toResponse(saved);
    }

    private void applyRequest(Company company, CompanyRequest request, String name, User owner) {
        company.setName(name);
        company.setIndustry(trimOrNull(request.getIndustry()));
        company.setWebsite(trimOrNull(request.getWebsite()));
        company.setEmail(trimOrNull(request.getEmail()));
        company.setPhone(trimOrNull(request.getPhone()));
        company.setAddress(trimOrNull(request.getAddress()));
        company.setCity(trimOrNull(request.getCity()));
        company.setCountry(trimOrNull(request.getCountry()));
        company.setCompanySize(request.getCompanySize());
        company.setBusinessDetails(trimOrNull(request.getBusinessDetails()));
        company.setOwner(owner);
    }

    private User resolveOwner(Long ownerId, User actorUser) {
        if (ownerId == null) {
            return actorUser;
        }
        if (actorUser.getRoleName() == RoleName.EMPLOYEE && !ownerId.equals(actorUser.getId())) {
            throw CrmException.forbidden("Employees can only assign themselves as company owner");
        }
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> CrmException.notFound("Owner user not found with id: " + ownerId));
        if (actorUser.getRoleName() != RoleName.SUPER_ADMIN && owner.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You cannot assign a Super Admin as company owner");
        }
        return owner;
    }

    private void assertCanAccessCompany(CustomUserDetails actor, Company company) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        if (company.getOwner() != null && company.getOwner().getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("Super Admin companies are restricted to Super Admin");
        }
        if (actor.getRoleName() == RoleName.ADMIN || actor.getRoleName() == RoleName.TEAM_LEAD) {
            return;
        }
        if (company.getOwner() != null && actor.getId().equals(company.getOwner().getId())) {
            return;
        }
        throw CrmException.forbidden("You do not have permission to access this company");
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}