package com.crm.backend.modules.module06_deal_pipeline.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module05_company_management.entity.Company;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.modules.module06_deal_pipeline.dto.CreateDealRequest;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealAssignRequest;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealResponse;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealStageUpdateRequest;
import com.crm.backend.modules.module06_deal_pipeline.dto.PipelineSummaryResponse;
import com.crm.backend.modules.module06_deal_pipeline.dto.UpdateDealRequest;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import com.crm.backend.modules.module06_deal_pipeline.mapper.DealMapper;
import com.crm.backend.modules.module06_deal_pipeline.repository.DealRepository;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import com.crm.backend.modules.module19_workflow_automation.service.WorkflowEngineService;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DealService {

    private final DealRepository dealRepository;
    private final CompanyRepository companyRepository;
    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final DealStageHistoryService dealStageHistoryService;
    private final DealMapper dealMapper;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final WorkflowEngineService workflowEngineService;

    @Transactional
    public DealResponse createDeal(CreateDealRequest request, CustomUserDetails actor, String ipAddress) {
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        Company company = resolveCompany(request.getCompanyId());
        Lead lead = resolveLead(request.getLeadId());
        User assignee = resolveAssignee(request.getAssignedToId(), actorUser);

        DealStage initialStage = request.getStage() != null ? request.getStage() : DealStage.NEW;
        int probability = request.getProbability() != null
                ? request.getProbability()
                : initialStage.getDefaultProbability();

        Deal deal = new Deal();
        deal.setName(request.getName().trim());
        deal.setCompany(company);
        deal.setContactId(request.getContactId());
        deal.setLead(lead);
        deal.setAssignedTo(assignee);
        deal.setCreatedBy(actorUser);
        deal.setStage(initialStage);
        deal.setAmount(request.getAmount() != null ? request.getAmount() : BigDecimal.ZERO);
        deal.setProbability(probability);
        deal.setExpectedCloseDate(request.getExpectedCloseDate());
        deal.setNotes(trimOrNull(request.getNotes()));
        deal.setIsArchived(false);
        if (initialStage.isClosed()) {
            deal.setClosedAt(Instant.now());
        }

        Deal saved = dealRepository.save(deal);

        dealStageHistoryService.recordStageChange(saved, null, initialStage, actorUser, "Deal created");

        if (assignee != null && !assignee.getId().equals(actorUser.getId())) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    assignee.getId(),
                    "New Deal Assigned",
                    actorUser.getFullName() + " assigned deal \"" + saved.getName() + "\" to you",
                    NotificationType.DEAL_ASSIGNED,
                    "Deal",
                    saved.getId()
            ));
        }

        auditLogService.log(
                actorUser,
                "DEAL_CREATED",
                "Deal",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\",\"amount\":" + saved.getAmount() + "}",
                ipAddress
        );

        return dealMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<DealResponse> listDeals(
            String search,
            DealStage stage,
            Long companyId,
            Long assignedToId,
            Boolean archived,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long effectiveAssignedToId = actor.getRoleName() == RoleName.EMPLOYEE
                ? actor.getId()
                : assignedToId;
        Boolean effectiveArchived = archived != null ? archived : Boolean.FALSE;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Page<DealResponse> page = dealRepository
                .searchDeals(trimOrNull(search), stage, companyId, effectiveAssignedToId, effectiveArchived, excludeSuperAdmin, pageable)
                .map(dealMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public DealResponse getDealById(Long id, CustomUserDetails actor) {
        Deal deal = dealRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Deal not found with id: " + id));
        assertCanAccessDeal(actor, deal);
        return dealMapper.toResponse(deal);
    }

    @Transactional
    public DealResponse updateDeal(
            Long id,
            UpdateDealRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Deal deal = dealRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Deal not found with id: " + id));
        assertCanAccessDeal(actor, deal);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        deal.setName(request.getName().trim());
        if (request.getCompanyId() != null) {
            deal.setCompany(resolveCompany(request.getCompanyId()));
        }
        deal.setContactId(request.getContactId());
        deal.setAmount(request.getAmount());
        if (request.getProbability() != null) {
            deal.setProbability(request.getProbability());
        }
        deal.setExpectedCloseDate(request.getExpectedCloseDate());
        deal.setNotes(trimOrNull(request.getNotes()));

        Deal saved = dealRepository.save(deal);

        auditLogService.log(
                actorUser,
                "DEAL_UPDATED",
                "Deal",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\"}",
                ipAddress
        );

        return dealMapper.toResponse(saved);
    }

    @Transactional
    public DealResponse updateStage(
            Long id,
            DealStageUpdateRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Deal deal = dealRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Deal not found with id: " + id));
        assertCanAccessDeal(actor, deal);

        if (Boolean.TRUE.equals(deal.getIsArchived())) {
            throw CrmException.badRequest("Cannot change stage of an archived deal");
        }

        DealStage targetStage = request.getStage();
        if (targetStage == DealStage.LOST && (request.getLostReason() == null || request.getLostReason().isBlank())) {
            throw CrmException.badRequest("Lost reason is required when marking a deal as LOST");
        }

        DealStage previousStage = deal.getStage();
        if (previousStage == targetStage) {
            return dealMapper.toResponse(deal);
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        deal.setStage(targetStage);
        deal.setProbability(targetStage.getDefaultProbability());
        deal.setClosedAt(targetStage.isClosed() ? Instant.now() : null);
        deal.setLostReason(targetStage == DealStage.LOST ? request.getLostReason().trim() : null);

        Deal saved = dealRepository.save(deal);

        dealStageHistoryService.recordStageChange(
                saved,
                previousStage,
                targetStage,
                actorUser,
                trimOrNull(request.getNotes())
        );

        notifyDealStageChanged(saved, previousStage, targetStage, actorUser);

        workflowEngineService.evaluate(
                WorkflowTriggerType.DEAL_STAGE_CHANGED,
                "Deal",
                saved.getId(),
                Map.of(
                        "stage", targetStage.name(),
                        "status", targetStage.name(),
                        "previousStage", previousStage.name()
                )
        );

        auditLogService.log(
                actorUser,
                "DEAL_STAGE_UPDATED",
                "Deal",
                saved.getId(),
                "{\"from\":\"" + previousStage + "\",\"to\":\"" + targetStage + "\"}",
                ipAddress
        );

        return dealMapper.toResponse(saved);
    }

    @Transactional
    public DealResponse assignDeal(
            Long id,
            DealAssignRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Deal deal = dealRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Deal not found with id: " + id));
        assertCanAccessDeal(actor, deal);

        User newAssignee = userRepository.findByIdWithDetails(request.getAssignedToId())
                .orElseThrow(() -> CrmException.notFound("Assignee user not found with id: " + request.getAssignedToId()));

        if (actor.getRoleName() != RoleName.SUPER_ADMIN && newAssignee.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You cannot assign deals to a Super Admin");
        }
        if (!Boolean.TRUE.equals(newAssignee.getIsActive())) {
            throw CrmException.badRequest("Cannot assign deal to a deactivated user");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        deal.setAssignedTo(newAssignee);
        Deal saved = dealRepository.save(deal);

        if (!newAssignee.getId().equals(actorUser.getId())) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    newAssignee.getId(),
                    "Deal Assigned",
                    actorUser.getFullName() + " assigned deal \"" + saved.getName() + "\" to you",
                    NotificationType.DEAL_ASSIGNED,
                    "Deal",
                    saved.getId()
            ));
        }

        auditLogService.log(
                actorUser,
                "DEAL_ASSIGNED",
                "Deal",
                saved.getId(),
                "{\"assignedToId\":" + newAssignee.getId() + "}",
                ipAddress
        );

        return dealMapper.toResponse(saved);
    }

    @Transactional
    public DealResponse archiveDeal(Long id, boolean archive, CustomUserDetails actor, String ipAddress) {
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            throw CrmException.forbidden("Employees cannot archive or restore deals");
        }

        Deal deal = dealRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Deal not found with id: " + id));
        assertCanAccessDeal(actor, deal);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        deal.setIsArchived(archive);
        Deal saved = dealRepository.save(deal);

        auditLogService.log(
                actorUser,
                archive ? "DEAL_ARCHIVED" : "DEAL_RESTORED",
                "Deal",
                saved.getId(),
                null,
                ipAddress
        );

        return dealMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PipelineSummaryResponse> getPipelineSummary(CustomUserDetails actor) {
        Long effectiveAssignedToId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Map<DealStage, PipelineSummaryResponse> summaryMap = new EnumMap<>(DealStage.class);
        for (Object[] row : dealRepository.aggregatePipelineByStage(effectiveAssignedToId, excludeSuperAdmin)) {
            DealStage stage = (DealStage) row[0];
            long count = ((Number) row[1]).longValue();
            BigDecimal total = (BigDecimal) row[2];
            summaryMap.put(stage, PipelineSummaryResponse.builder()
                    .stage(stage)
                    .dealCount(count)
                    .totalValue(total)
                    .build());
        }

        return Arrays.stream(DealStage.values())
                .map(stage -> summaryMap.getOrDefault(
                        stage,
                        PipelineSummaryResponse.builder()
                                .stage(stage)
                                .dealCount(0L)
                                .totalValue(BigDecimal.ZERO)
                                .build()
                ))
                .toList();
    }

    private void assertCanAccessDeal(CustomUserDetails actor, Deal deal) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        boolean ownedBySuperAdmin = (deal.getAssignedTo() != null && deal.getAssignedTo().getRoleName() == RoleName.SUPER_ADMIN)
                || (deal.getAssignedTo() == null && deal.getCreatedBy() != null && deal.getCreatedBy().getRoleName() == RoleName.SUPER_ADMIN);
        if (ownedBySuperAdmin) {
            throw CrmException.forbidden("Super Admin deals are restricted to Super Admin");
        }
        if (actor.getRoleName() == RoleName.ADMIN || actor.getRoleName() == RoleName.TEAM_LEAD) {
            return;
        }
        boolean isAssignee = deal.getAssignedTo() != null && actor.getId().equals(deal.getAssignedTo().getId());
        boolean isCreator = deal.getCreatedBy() != null && actor.getId().equals(deal.getCreatedBy().getId());
        if (!isAssignee && !isCreator) {
            throw CrmException.forbidden("You do not have permission to access this deal");
        }
    }

    private Company resolveCompany(Long companyId) {
        if (companyId == null) {
            return null;
        }
        return companyRepository.findById(companyId)
                .orElseThrow(() -> CrmException.notFound("Company not found with id: " + companyId));
    }

    private Lead resolveLead(Long leadId) {
        if (leadId == null) {
            return null;
        }
        return leadRepository.findById(leadId)
                .orElseThrow(() -> CrmException.notFound("Lead not found with id: " + leadId));
    }

    private User resolveAssignee(Long assignedToId, User actorUser) {
        if (assignedToId == null) {
            return actorUser;
        }
        User assignee = userRepository.findByIdWithDetails(assignedToId)
                .orElseThrow(() -> CrmException.notFound("Assignee user not found with id: " + assignedToId));
        if (actorUser.getRoleName() != RoleName.SUPER_ADMIN && assignee.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You cannot assign deals to a Super Admin");
        }
        if (!Boolean.TRUE.equals(assignee.getIsActive())) {
            throw CrmException.badRequest("Cannot assign deal to a deactivated user");
        }
        return assignee;
    }

    private void notifyDealStageChanged(Deal deal, DealStage fromStage, DealStage toStage, User actorUser) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (deal.getAssignedTo() != null && !deal.getAssignedTo().getId().equals(actorUser.getId())) {
            recipients.add(deal.getAssignedTo().getId());
        }
        if (deal.getCreatedBy() != null && !deal.getCreatedBy().getId().equals(actorUser.getId())) {
            recipients.add(deal.getCreatedBy().getId());
        }
        String message = actorUser.getFullName() + " moved \"" + deal.getName() + "\" from " + fromStage + " to " + toStage;
        for (Long userId : recipients) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    userId,
                    "Deal Stage Updated",
                    message,
                    NotificationType.DEAL_STAGE_CHANGED,
                    "Deal",
                    deal.getId()
            ));
        }
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}