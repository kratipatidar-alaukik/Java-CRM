package com.crm.backend.modules.module11_campaign_management;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CreateCampaignRequest;
import com.crm.backend.modules.module11_campaign_management.entity.Campaign;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignMember;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignMemberStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignType;
import com.crm.backend.modules.module11_campaign_management.mapper.CampaignMapper;
import com.crm.backend.modules.module11_campaign_management.repository.CampaignMemberRepository;
import com.crm.backend.modules.module11_campaign_management.repository.CampaignRepository;
import com.crm.backend.modules.module11_campaign_management.service.CampaignService;
import com.crm.backend.modules.module11_campaign_management.validation.CampaignValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CampaignServiceTest {

    @Mock
    private CampaignRepository campaignRepository;
    @Mock
    private CampaignMemberRepository memberRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ContactRepository contactRepository;
    @Mock
    private AuditLogService auditLogService;

    private CampaignService campaignService;
    private User adminUser;
    private CustomUserDetails adminPrincipal;

    @BeforeEach
    void setUp() {
        campaignService = new CampaignService(
                campaignRepository,
                memberRepository,
                userRepository,
                contactRepository,
                new CampaignMapper(),
                new CampaignValidator(),
                auditLogService
        );

        Role adminRole = new Role();
        adminRole.setName(RoleName.ADMIN);
        adminRole.setHierarchyLevel(3);

        adminUser = new User();
        adminUser.setId(5L);
        adminUser.setFirstName("Neha");
        adminUser.setLastName("Kapoor");
        adminUser.setEmail("neha@crm.com");
        adminUser.setPasswordHash("hashed");
        adminUser.setRole(adminRole);
        adminUser.setIsActive(true);
        adminUser.setTokenVersion(0);

        adminPrincipal = CustomUserDetails.from(adminUser);
    }

    @Test
    void createCampaign_succeedsInDraftStatus() {
        CreateCampaignRequest req = new CreateCampaignRequest();
        req.setName("Q4 Enterprise Outreach");
        req.setCampaignType(CampaignType.EMAIL);
        req.setSubjectLine("Cut Ops Costs 30%");
        req.setBudgetAmount(BigDecimal.valueOf(5000));
        req.setExpectedRevenue(BigDecimal.valueOf(25000));

        when(campaignRepository.existsByNameIgnoreCase("Q4 Enterprise Outreach")).thenReturn(false);
        when(userRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(adminUser));
        when(campaignRepository.save(any(Campaign.class))).thenAnswer(inv -> {
            Campaign c = inv.getArgument(0);
            c.setId(101L);
            return c;
        });
        when(memberRepository.getCampaignFunnelMetrics(101L)).thenReturn(new Object[]{0L, 0L, 0L, 0L, 0L});

        CampaignResponse res = campaignService.createCampaign(req, adminPrincipal, "127.0.0.1");

        assertNotNull(res);
        assertEquals(101L, res.getId());
        assertEquals(CampaignStatus.DRAFT, res.getStatus());
        verify(auditLogService).log(any(), any(), any(), any(), any(), any());
    }

    @Test
    void createCampaign_throwsWhenEndDateBeforeStartDate() {
        Instant now = Instant.now();
        CreateCampaignRequest req = new CreateCampaignRequest();
        req.setName("Invalid Dates");
        req.setCampaignType(CampaignType.WEBINAR);
        req.setStartDate(now.plus(5, ChronoUnit.DAYS));
        req.setEndDate(now);

        when(campaignRepository.existsByNameIgnoreCase("Invalid Dates")).thenReturn(false);

        assertThrows(CrmException.class, () -> campaignService.createCampaign(req, adminPrincipal, "127.0.0.1"));
    }

    @Test
    void launchCampaign_activatesAndMarksTargetedMembersSent() {
        Campaign campaign = new Campaign();
        campaign.setId(44L);
        campaign.setName("Spring Promo");
        campaign.setCampaignType(CampaignType.WHATSAPP);
        campaign.setStatus(CampaignStatus.DRAFT);
        campaign.setOwner(adminUser);
        campaign.setCreatedBy(adminUser);

        CampaignMember member = new CampaignMember();
        member.setId(1L);
        member.setCampaign(campaign);
        member.setMemberStatus(CampaignMemberStatus.TARGETED);

        when(campaignRepository.findByIdWithDetails(44L)).thenReturn(Optional.of(campaign));
        when(memberRepository.findByCampaignId(44L)).thenReturn(List.of(member));
        when(campaignRepository.save(any(Campaign.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(5L)).thenReturn(Optional.of(adminUser));
        when(memberRepository.getCampaignFunnelMetrics(44L)).thenReturn(new Object[]{1L, 1L, 0L, 0L, 0L});

        CampaignResponse res = campaignService.launchCampaign(44L, adminPrincipal, "127.0.0.1");

        assertEquals(CampaignStatus.ACTIVE, res.getStatus());
        assertEquals(CampaignMemberStatus.SENT, member.getMemberStatus());
        assertNotNull(member.getSentAt());
    }
}