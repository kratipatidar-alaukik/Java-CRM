package com.crm.backend.modules.module11_campaign_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import com.crm.backend.modules.module10_communication_webhooks.service.CommunicationService;
import com.crm.backend.modules.module11_campaign_management.dto.AddCampaignMembersRequest;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignMemberResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignMetricsResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignStatusUpdateRequest;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignSummaryResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CreateCampaignRequest;
import com.crm.backend.modules.module11_campaign_management.dto.ExternalRecipientRequest;
import com.crm.backend.modules.module11_campaign_management.dto.UpdateCampaignRequest;
import com.crm.backend.modules.module11_campaign_management.dto.UpdateMemberStatusRequest;
import com.crm.backend.modules.module11_campaign_management.entity.Campaign;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignMember;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignMemberStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignType;
import com.crm.backend.modules.module11_campaign_management.mapper.CampaignMapper;
import com.crm.backend.modules.module11_campaign_management.repository.CampaignMemberRepository;
import com.crm.backend.modules.module11_campaign_management.repository.CampaignRepository;
import com.crm.backend.modules.module11_campaign_management.validation.CampaignValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CampaignService {

    private final CampaignRepository campaignRepository;
    private final CampaignMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final CampaignMapper campaignMapper;
    private final CampaignValidator campaignValidator;
    private final AuditLogService auditLogService;
    private CommunicationService communicationService;

    @Autowired(required = false)
    public void setCommunicationService(CommunicationService communicationService) {
        this.communicationService = communicationService;
    }

    @Transactional
    public CampaignResponse createCampaign(CreateCampaignRequest request, CustomUserDetails actor, String ipAddress) {
        String name = request.getName().trim();
        if (campaignRepository.existsByNameIgnoreCase(name)) {
            throw CrmException.conflict("A campaign named '" + name + "' already exists");
        }

        campaignValidator.validateDates(request.getStartDate(), request.getEndDate());
        campaignValidator.validateAmounts(request.getBudgetAmount(), request.getActualCost(), request.getExpectedRevenue());

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        User owner = resolveOwner(request.getOwnerId(), actor, actorUser);

        Campaign campaign = new Campaign();
        campaign.setName(name);
        campaign.setDescription(trimOrNull(request.getDescription()));
        campaign.setCampaignType(request.getCampaignType());
        campaign.setStatus(CampaignStatus.DRAFT);
        campaign.setSubjectLine(trimOrNull(request.getSubjectLine()));
        campaign.setContentBody(trimOrNull(request.getContentBody()));
        campaign.setStartDate(request.getStartDate());
        campaign.setEndDate(request.getEndDate());
        campaign.setBudgetAmount(defaultZero(request.getBudgetAmount()));
        campaign.setActualCost(defaultZero(request.getActualCost()));
        campaign.setExpectedRevenue(defaultZero(request.getExpectedRevenue()));
        campaign.setOwner(owner);
        campaign.setCreatedBy(actorUser);

        Campaign saved = campaignRepository.save(campaign);
        auditLogService.log(
                actorUser,
                "CAMPAIGN_CREATED",
                "Campaign",
                saved.getId(),
                "{\"name\":\"" + escapeJson(saved.getName()) + "\"}",
                ipAddress
        );

        return campaignMapper.toResponse(saved, buildMetrics(saved));
    }

    @Transactional(readOnly = true)
    public PagedResponse<CampaignResponse> listCampaigns(
            String search,
            CampaignStatus status,
            CampaignType campaignType,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;

        Page<CampaignResponse> page = campaignRepository.searchCampaigns(
                trimOrNull(search),
                status,
                campaignType,
                userScopeId,
                teamLeadScopeId,
                pageable
        ).map(c -> campaignMapper.toResponse(c, buildMetrics(c)));

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public CampaignResponse getCampaignById(Long id, CustomUserDetails actor) {
        Campaign campaign = campaignRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + id));
        assertCanAccess(actor, campaign);
        return campaignMapper.toResponse(campaign, buildMetrics(campaign));
    }

    @Transactional
    public CampaignResponse updateCampaign(
            Long id,
            UpdateCampaignRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Campaign campaign = campaignRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + id));

        assertCanAccess(actor, campaign);

        String name = request.getName().trim();
        if (campaignRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw CrmException.conflict("A campaign named '" + name + "' already exists");
        }

        campaignValidator.validateDates(request.getStartDate(), request.getEndDate());
        campaignValidator.validateAmounts(request.getBudgetAmount(), request.getActualCost(), request.getExpectedRevenue());
        campaignValidator.validateStatusTransition(campaign.getStatus(), request.getStatus());

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        if (request.getOwnerId() != null && !request.getOwnerId().equals(campaign.getOwner().getId())) {
            campaign.setOwner(resolveOwner(request.getOwnerId(), actor, actorUser));
        }

        campaign.setName(name);
        campaign.setDescription(trimOrNull(request.getDescription()));
        campaign.setCampaignType(request.getCampaignType());
        campaign.setStatus(request.getStatus());
        campaign.setSubjectLine(trimOrNull(request.getSubjectLine()));
        campaign.setContentBody(trimOrNull(request.getContentBody()));
        campaign.setStartDate(request.getStartDate());
        campaign.setEndDate(request.getEndDate());
        campaign.setBudgetAmount(defaultZero(request.getBudgetAmount()));
        campaign.setActualCost(defaultZero(request.getActualCost()));
        campaign.setExpectedRevenue(defaultZero(request.getExpectedRevenue()));

        Campaign saved = campaignRepository.save(campaign);
        auditLogService.log(
                actorUser,
                "CAMPAIGN_UPDATED",
                "Campaign",
                saved.getId(),
                "{\"status\":\"" + saved.getStatus() + "\"}",
                ipAddress
        );

        return campaignMapper.toResponse(saved, buildMetrics(saved));
    }

    @Transactional
    public CampaignResponse updateCampaignStatus(
            Long id,
            CampaignStatusUpdateRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Campaign campaign = campaignRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + id));

        assertCanAccess(actor, campaign);
        campaignValidator.validateStatusTransition(campaign.getStatus(), request.getStatus());

        campaign.setStatus(request.getStatus());
        Campaign saved = campaignRepository.save(campaign);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "CAMPAIGN_STATUS_UPDATED",
                "Campaign",
                saved.getId(),
                "{\"status\":\"" + saved.getStatus() + "\"}",
                ipAddress
        );

        return campaignMapper.toResponse(saved, buildMetrics(saved));
    }

    @Transactional
    public CampaignResponse launchCampaign(Long id, CustomUserDetails actor, String ipAddress) {
        Campaign campaign = campaignRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + id));

        assertCanAccess(actor, campaign);
        if (campaign.getStatus() == CampaignStatus.CANCELLED || campaign.getStatus() == CampaignStatus.COMPLETED) {
            throw CrmException.badRequest("Cannot launch a campaign with status " + campaign.getStatus());
        }

        campaign.setStatus(CampaignStatus.ACTIVE);
        if (campaign.getStartDate() == null) {
            campaign.setStartDate(Instant.now());
        }

        List<CampaignMember> members = memberRepository.findByCampaignId(id);
        Instant now = Instant.now();
        int dispatchedCount = 0;
        boolean sendViaSmtp = campaign.getCampaignType() == CampaignType.EMAIL && communicationService != null;
        String emailSubject = (campaign.getSubjectLine() != null && !campaign.getSubjectLine().isBlank())
                ? campaign.getSubjectLine().trim()
                : campaign.getName();
        String baseBody = (campaign.getContentBody() != null && !campaign.getContentBody().isBlank())
                ? campaign.getContentBody().trim()
                : (campaign.getDescription() != null && !campaign.getDescription().isBlank()
                        ? campaign.getDescription().trim()
                        : "Updates from " + campaign.getName());

        for (CampaignMember member : members) {
            if (member.getMemberStatus() != CampaignMemberStatus.TARGETED) {
                continue;
            }
            if (sendViaSmtp) {
                String recipientEmail = member.getRecipientEmail() != null ? member.getRecipientEmail().trim() : "";
                if (recipientEmail.isEmpty() || !recipientEmail.contains("@")) {
                    member.setMemberStatus(CampaignMemberStatus.BOUNCED);
                    member.setNotes("Skipped: invalid or missing recipient email");
                    continue;
                }
                String greeting = (member.getRecipientName() != null && !member.getRecipientName().isBlank())
                        ? "Hello " + member.getRecipientName().trim() + ",\n\n"
                        : "Hello,\n\n";
                CommunicationMessageResponse dispatchRes = communicationService.sendEmailWithAttachment(
                        recipientEmail,
                        emailSubject,
                        greeting + baseBody,
                        member.getContact(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        actor,
                        ipAddress
                );
                if (dispatchRes.getStatus() == DeliveryStatus.FAILED) {
                    member.setMemberStatus(CampaignMemberStatus.BOUNCED);
                    member.setNotes(dispatchRes.getErrorMessage() != null ? dispatchRes.getErrorMessage() : "SMTP dispatch failed");
                } else {
                    member.setMemberStatus(CampaignMemberStatus.SENT);
                    member.setSentAt(now);
                    dispatchedCount++;
                }
            } else {
                member.setMemberStatus(CampaignMemberStatus.SENT);
                member.setSentAt(now);
                dispatchedCount++;
            }
        }
        if (!members.isEmpty()) {
            memberRepository.saveAll(members);
        }

        Campaign saved = campaignRepository.save(campaign);
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "CAMPAIGN_LAUNCHED",
                "Campaign",
                saved.getId(),
                "{\"dispatchedCount\":" + dispatchedCount + "}",
                ipAddress
        );

        return campaignMapper.toResponse(saved, buildMetrics(saved));
    }

    @Transactional
    public void deleteCampaign(Long id, CustomUserDetails actor, String ipAddress) {
        Campaign campaign = campaignRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + id));

        assertCanAccess(actor, campaign);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        campaignRepository.delete(campaign);

        auditLogService.log(
                actorUser,
                "CAMPAIGN_DELETED",
                "Campaign",
                id,
                "{\"name\":\"" + escapeJson(campaign.getName()) + "\"}",
                ipAddress
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<CampaignMemberResponse> listMembers(
            Long campaignId,
            CampaignMemberStatus status,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Campaign campaign = campaignRepository.findByIdWithDetails(campaignId)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + campaignId));
        assertCanAccess(actor, campaign);

        Page<CampaignMemberResponse> page = memberRepository
                .findByCampaignIdFiltered(campaignId, status, pageable)
                .map(campaignMapper::toMemberResponse);

        return PagedResponse.from(page);
    }

    @Transactional
    public List<CampaignMemberResponse> addMembers(
            Long campaignId,
            AddCampaignMembersRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Campaign campaign = campaignRepository.findByIdWithDetails(campaignId)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + campaignId));

        assertCanAccess(actor, campaign);
        campaignValidator.validateMembersRequest(request);

        int added = 0;

        if (request.getContactIds() != null) {
            for (Long contactId : request.getContactIds()) {
                if (contactId == null || memberRepository.existsByCampaignIdAndContactId(campaignId, contactId)) {
                    continue;
                }
                Contact contact = contactRepository.findById(contactId)
                        .orElseThrow(() -> CrmException.notFound("Contact not found with id: " + contactId));

                CampaignMember member = new CampaignMember();
                member.setCampaign(campaign);
                member.setContact(contact);
                member.setRecipientName(contact.getFullName());
                member.setRecipientEmail(contact.getEmail());
                member.setRecipientPhone(contact.getPhone());
                member.setMemberStatus(CampaignMemberStatus.TARGETED);
                memberRepository.save(member);
                added++;
            }
        }

        if (request.getExternalRecipients() != null) {
            for (ExternalRecipientRequest ext : request.getExternalRecipients()) {
                CampaignMember member = new CampaignMember();
                member.setCampaign(campaign);
                member.setLeadId(ext.getLeadId());
                member.setRecipientName(trimOrNull(ext.getRecipientName()));
                member.setRecipientEmail(trimOrNull(ext.getRecipientEmail()));
                member.setRecipientPhone(trimOrNull(ext.getRecipientPhone()));
                member.setNotes(trimOrNull(ext.getNotes()));
                member.setMemberStatus(CampaignMemberStatus.TARGETED);
                memberRepository.save(member);
                added++;
            }
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "CAMPAIGN_MEMBERS_ADDED",
                "Campaign",
                campaignId,
                "{\"addedCount\":" + added + "}",
                ipAddress
        );

        return memberRepository.findByCampaignId(campaignId).stream()
                .map(campaignMapper::toMemberResponse)
                .toList();
    }

    @Transactional
    public CampaignMemberResponse updateMemberStatus(
            Long campaignId,
            Long memberId,
            UpdateMemberStatusRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Campaign campaign = campaignRepository.findByIdWithDetails(campaignId)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + campaignId));
        assertCanAccess(actor, campaign);

        CampaignMember member = memberRepository.findByIdAndCampaignId(memberId, campaignId)
                .orElseThrow(() -> CrmException.notFound("Campaign member not found"));

        member.setMemberStatus(request.getMemberStatus());
        if (request.getNotes() != null) {
            member.setNotes(trimOrNull(request.getNotes()));
        }
        if (request.getMemberStatus() == CampaignMemberStatus.SENT && member.getSentAt() == null) {
            member.setSentAt(Instant.now());
        }
        if ((request.getMemberStatus() == CampaignMemberStatus.RESPONDED
                || request.getMemberStatus() == CampaignMemberStatus.CONVERTED)
                && member.getRespondedAt() == null) {
            member.setRespondedAt(Instant.now());
        }

        CampaignMember saved = memberRepository.save(member);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "CAMPAIGN_MEMBER_STATUS_UPDATED",
                "CampaignMember",
                saved.getId(),
                "{\"status\":\"" + saved.getMemberStatus() + "\"}",
                ipAddress
        );

        return campaignMapper.toMemberResponse(saved);
    }

    @Transactional
    public void removeMember(Long campaignId, Long memberId, CustomUserDetails actor, String ipAddress) {
        Campaign campaign = campaignRepository.findByIdWithDetails(campaignId)
                .orElseThrow(() -> CrmException.notFound("Campaign not found with id: " + campaignId));
        assertCanAccess(actor, campaign);

        CampaignMember member = memberRepository.findByIdAndCampaignId(memberId, campaignId)
                .orElseThrow(() -> CrmException.notFound("Campaign member not found"));

        memberRepository.delete(member);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "CAMPAIGN_MEMBER_REMOVED",
                "Campaign",
                campaignId,
                "{\"memberId\":" + memberId + "}",
                ipAddress
        );
    }

    @Transactional(readOnly = true)
    public CampaignSummaryResponse getSummary(CustomUserDetails actor) {
        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;

        Object[] raw = campaignRepository.getSummaryCounts(userScopeId, teamLeadScopeId);
        Object[] counts = (raw != null && raw.length == 1 && raw[0] instanceof Object[])
                ? (Object[]) raw[0]
                : raw;

        return CampaignSummaryResponse.builder()
                .totalCampaigns(toLong(counts, 0))
                .activeCampaigns(toLong(counts, 1))
                .draftCampaigns(toLong(counts, 2))
                .completedCampaigns(toLong(counts, 3))
                .totalBudget(toBigDecimal(counts, 4))
                .totalExpectedRevenue(toBigDecimal(counts, 5))
                .build();
    }

    private CampaignMetricsResponse buildMetrics(Campaign campaign) {
        Object[] raw = memberRepository.getCampaignFunnelMetrics(campaign.getId());
        Object[] counts = (raw != null && raw.length == 1 && raw[0] instanceof Object[])
                ? (Object[]) raw[0]
                : raw;

        long total = toLong(counts, 0);
        long sent = toLong(counts, 1);
        long opened = toLong(counts, 2);
        long responded = toLong(counts, 3);
        long converted = toLong(counts, 4);

        long denominator = sent > 0 ? sent : total;
        double conversionRate = denominator > 0
                ? BigDecimal.valueOf((converted * 100.0) / denominator).setScale(2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        double roi = 0.0;
        if (campaign.getActualCost() != null && campaign.getActualCost().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal net = defaultZero(campaign.getExpectedRevenue()).subtract(campaign.getActualCost());
            roi = net.multiply(BigDecimal.valueOf(100))
                    .divide(campaign.getActualCost(), 2, RoundingMode.HALF_UP)
                    .doubleValue();
        }

        return CampaignMetricsResponse.builder()
                .totalMembers(total)
                .sentCount(sent)
                .openedCount(opened)
                .respondedCount(responded)
                .convertedCount(converted)
                .conversionRatePercent(conversionRate)
                .roiPercent(roi)
                .build();
    }

    private User resolveOwner(Long ownerId, CustomUserDetails actor, User actorUser) {
        if (ownerId == null || ownerId.equals(actor.getId())) {
            return actorUser;
        }
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            throw CrmException.forbidden("Employees cannot assign campaigns to other owners");
        }
        return userRepository.findByIdWithDetails(ownerId)
                .orElseThrow(() -> CrmException.notFound("Owner user not found"));
    }

    private void assertCanAccess(CustomUserDetails actor, Campaign campaign) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN || actor.getRoleName() == RoleName.ADMIN) {
            return;
        }
        User owner = campaign.getOwner();
        if (owner != null && actor.getId().equals(owner.getId())) {
            return;
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && owner != null) {
            boolean direct = owner.getManager() != null && actor.getId().equals(owner.getManager().getId());
            boolean team = owner.getTeam() != null && owner.getTeam().getTeamLead() != null
                    && actor.getId().equals(owner.getTeam().getTeamLead().getId());
            if (direct || team) {
                return;
            }
        }
        throw CrmException.forbidden("You do not have permission to access this campaign");
    }

    private long toLong(Object[] row, int index) {
        if (row == null || index >= row.length || row[index] == null) return 0L;
        return ((Number) row[index]).longValue();
    }

    private BigDecimal toBigDecimal(Object[] row, int index) {
        if (row == null || index >= row.length || row[index] == null) return BigDecimal.ZERO;
        Object val = row[index];
        return val instanceof BigDecimal bd ? bd : BigDecimal.valueOf(((Number) val).doubleValue());
    }

    private BigDecimal defaultZero(BigDecimal val) {
        return val == null ? BigDecimal.ZERO : val;
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String escapeJson(String value) {
        return value == null ? "" : value.replace("\"", "\\\"");
    }
}