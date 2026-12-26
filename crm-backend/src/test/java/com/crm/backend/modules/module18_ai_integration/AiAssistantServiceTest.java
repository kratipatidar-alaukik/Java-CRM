package com.crm.backend.modules.module18_ai_integration;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.integration.ai.AiProvider;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.entity.LeadPriority;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module09_activity_management.repository.ActivityRepository;
import com.crm.backend.modules.module11_campaign_management.repository.CampaignRepository;
import com.crm.backend.modules.module12_support_ticket_management.repository.SupportTicketRepository;
import com.crm.backend.modules.module13_product_service_management.repository.ProductRepository;
import com.crm.backend.modules.module16_reports_analytics.dto.LeadReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.SalesReportResponse;
import com.crm.backend.modules.module16_reports_analytics.service.ReportService;
import com.crm.backend.modules.module18_ai_integration.dto.AiChatRequest;
import com.crm.backend.modules.module18_ai_integration.dto.AiChatResponse;
import com.crm.backend.modules.module18_ai_integration.dto.LeadScoreResponse;
import com.crm.backend.modules.module18_ai_integration.entity.AiLeadScore;
import com.crm.backend.modules.module18_ai_integration.guard.AiPermissionGuard;
import com.crm.backend.modules.module18_ai_integration.repository.AiLeadScoreRepository;
import com.crm.backend.modules.module18_ai_integration.service.AiInteractionRecorder;
import com.crm.backend.modules.module18_ai_integration.service.ChatbotService;
import com.crm.backend.modules.module18_ai_integration.service.LeadScoringService;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiAssistantServiceTest {

    @Mock private LeadRepository leadRepository;
    @Mock private ActivityRepository activityRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private AiLeadScoreRepository aiLeadScoreRepository;
    @Mock private UserRepository userRepository;
    @Mock private AiProvider aiProvider;
    @Mock private AiInteractionRecorder interactionRecorder;

    @Mock private ReportService reportService;
    @Mock private SupportTicketRepository ticketRepository;
    @Mock private MeetingRepository meetingRepository;
    @Mock private ContactRepository contactRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private CampaignRepository campaignRepository;
    @Mock private ProductRepository productRepository;

    private AiPermissionGuard permissionGuard;
    private LeadScoringService leadScoringService;
    private ChatbotService chatbotService;

    @BeforeEach
    void setUp() {
        permissionGuard = new AiPermissionGuard();
        leadScoringService = new LeadScoringService(
                leadRepository,
                activityRepository,
                taskRepository,
                aiLeadScoreRepository,
                userRepository,
                permissionGuard,
                aiProvider,
                interactionRecorder
        );
        chatbotService = new ChatbotService(
                reportService,
                taskRepository,
                ticketRepository,
                meetingRepository,
                contactRepository,
                companyRepository,
                campaignRepository,
                productRepository,
                permissionGuard,
                aiProvider,
                interactionRecorder
        );
    }

    @Test
    void employeeCannotScoreLeadOwnedByAnotherUser() {
        User owner = buildUser(20L, RoleName.EMPLOYEE);
        Lead lead = new Lead();
        lead.setId(5L);
        lead.setFirstName("Asha");
        lead.setLastName("Patel");
        lead.setAssignedTo(owner);
        lead.setCreatedBy(owner);

        CustomUserDetails otherEmployee = CustomUserDetails.from(buildUser(99L, RoleName.EMPLOYEE));
        when(leadRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(lead));

        CrmException ex = assertThrows(CrmException.class, () -> leadScoringService.scoreLead(5L, otherEmployee));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void qualifiedHighPriorityLeadProducesHotScore() {
        User admin = buildUser(1L, RoleName.ADMIN);
        CustomUserDetails actor = CustomUserDetails.from(admin);

        Lead lead = new Lead();
        lead.setId(10L);
        lead.setFirstName("Rohan");
        lead.setLastName("Mehta");
        lead.setEmail("rohan@acme.com");
        lead.setPhone("+15550101");
        lead.setCompanyName("Acme Corp");
        lead.setJobTitle("VP Sales");
        lead.setStatus(LeadStatus.QUALIFIED);
        lead.setPriority(LeadPriority.HIGH);
        lead.setAssignedTo(admin);

        when(leadRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(lead));
        when(activityRepository.searchActivities(any(), any(), any(), any(), eq(10L), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Page.empty());
        when(taskRepository.searchTasks(any(), any(), any(), any(), eq(10L), any(), any(), any(), any(), any()))
                .thenReturn(Page.empty());
        when(aiProvider.generateText(any(), any())).thenReturn(Optional.empty());
        when(aiProvider.isLiveModelConfigured()).thenReturn(false);
        when(aiLeadScoreRepository.findByLeadId(10L)).thenReturn(Optional.empty());
        when(aiLeadScoreRepository.save(any(AiLeadScore.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        LeadScoreResponse response = leadScoringService.scoreLead(10L, actor);

        assertEquals("HOT", response.getTier());
        assertTrue(response.getScore() >= 75);
        assertEquals("CRM_SMART_ENGINE", response.getProviderMode());
    }

    @Test
    void chatbotUsesEmployeeScopeWhenQueryingMetricsAndNeverRepeatsSuggestions() {
        CustomUserDetails employee = CustomUserDetails.from(buildUser(42L, RoleName.EMPLOYEE));
        AiChatRequest request = new AiChatRequest();
        request.setMessage("Summarize my pipeline");

        when(reportService.getLeadReport(null, null, 42L, employee)).thenReturn(
                LeadReportResponse.builder()
                        .totalLeads(8).newLeads(2).contactedLeads(2).qualifiedLeads(2)
                        .convertedLeads(2).lostLeads(0).conversionRatePercent(25.0)
                        .byStatus(List.of()).bySource(List.of())
                        .build()
        );
        when(reportService.getSalesReport(null, null, 42L, employee)).thenReturn(
                SalesReportResponse.builder()
                        .totalDeals(4).openDeals(3).wonDeals(1).lostDeals(0)
                        .winRatePercent(100.0).openPipelineValue(new BigDecimal("15000"))
                        .wonRevenue(new BigDecimal("5000")).averageWonDealSize(new BigDecimal("5000"))
                        .byStage(List.of())
                        .build()
        );
        when(taskRepository.searchTasks(any(), any(), any(), any(), any(), any(), any(), eq(42L), any(), any()))
                .thenReturn(Page.empty());
        when(ticketRepository.searchTickets(any(), any(), any(), any(), any(), any(), eq(42L), any(), any()))
                .thenReturn(Page.empty());
        when(meetingRepository.searchMeetings(any(), any(), any(), any(), any(), any(), any(), any(), eq(42L), any(), any()))
                .thenReturn(Page.empty());
        when(contactRepository.searchContacts(any(), any(), any(), eq(42L), any(), any()))
                .thenReturn(Page.empty());
        when(companyRepository.searchCompanies(any(), any(), any(), any(), eq(42L), any()))
                .thenReturn(Page.empty());
        when(campaignRepository.searchCampaigns(any(), any(), any(), eq(42L), any(), any()))
                .thenReturn(Page.empty());
        when(productRepository.searchProducts(any(), any(), any(), any()))
                .thenReturn(Page.empty());
        when(aiProvider.generateText(any(), any())).thenReturn(Optional.empty());
        when(aiProvider.getProviderModeLabel()).thenReturn("CRM_SMART_ENGINE");

        AiChatResponse response = chatbotService.chat(request, employee);

        verify(reportService).getLeadReport(null, null, 42L, employee);
        verify(reportService).getSalesReport(null, null, 42L, employee);
        assertTrue(response.getAnswer().contains("15000"));
        assertTrue(response.getScopeApplied().contains("Employee"));
        assertTrue(response.getSuggestions().stream().noneMatch(s -> s.equalsIgnoreCase(request.getMessage())));

        // Second turn excluding first-turn suggestions must yield completely different questions
        AiChatRequest turn2 = new AiChatRequest();
        turn2.setMessage("Show my deals breakdown by pipeline stage");
        turn2.setExcludeQuestions(response.getSuggestions());
        AiChatResponse response2 = chatbotService.chat(turn2, employee);

        assertEquals(3, response2.getSuggestions().size());
        for (String firstTurnQ : response.getSuggestions()) {
            assertTrue(response2.getSuggestions().stream().noneMatch(s -> s.equalsIgnoreCase(firstTurnQ)));
        }
    }

    private User buildUser(Long id, RoleName roleName) {
        Role role = new Role();
        role.setName(roleName);
        role.setHierarchyLevel(roleName.getHierarchyLevel());
        role.setPermissions(Set.of());

        User user = new User();
        user.setId(id);
        user.setEmail("user" + id + "@crm.local");
        user.setFirstName("User");
        user.setLastName(String.valueOf(id));
        user.setPasswordHash("encoded");
        user.setRole(role);
        user.setIsActive(true);
        user.setTokenVersion(1);
        return user;
    }
}
