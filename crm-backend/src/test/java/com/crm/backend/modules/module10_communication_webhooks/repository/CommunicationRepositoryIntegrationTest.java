package com.crm.backend.modules.module10_communication_webhooks.repository;

import com.crm.backend.modules.module01_auth_user_management.repository.AuditLogRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.LoginHistoryRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.modules.module06_deal_pipeline.repository.DealRepository;
import com.crm.backend.modules.module07_task_followup.repository.FollowUpRepository;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module09_activity_management.repository.ActivityRepository;
import com.crm.backend.modules.module12_support_ticket_management.repository.SupportTicketRepository;
import com.crm.backend.modules.module13_product_service_management.repository.ProductRepository;
import com.crm.backend.modules.module16_reports_analytics.query.ReportQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@SpringBootTest
class CommunicationRepositoryIntegrationTest {

    @Autowired private CommunicationMessageRepository messageRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private LoginHistoryRepository loginHistoryRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private LeadRepository leadRepository;
    @Autowired private ContactRepository contactRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private DealRepository dealRepository;
    @Autowired private FollowUpRepository followUpRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private MeetingRepository meetingRepository;
    @Autowired private ActivityRepository activityRepository;
    @Autowired private SupportTicketRepository supportTicketRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ReportQueryService reportQueryService;

    @Test
    void allScopedQueriesExecuteCleanlyAcrossMySql() {
        PageRequest page = PageRequest.of(0, 10);
        Instant now = Instant.now();
        Instant yesterday = now.minus(1, ChronoUnit.DAYS);
        Instant tomorrow = now.plus(1, ChronoUnit.DAYS);

        for (boolean exclude : new boolean[]{false, true}) {
            messageRepository.summarizeCounts(null, null, exclude);
            messageRepository.searchMessages(null, null, null, null, null, null, null, exclude, page);

            auditLogRepository.searchAuditLogs(null, null, null, null, exclude, page);
            loginHistoryRepository.searchLoginHistory(null, null, null, exclude, page);
            userRepository.searchUsers(null, null, exclude, null, null, null, page);

            leadRepository.searchLeads(null, null, null, null, null, null, exclude, page);
            leadRepository.findAllForExport(null, null, null, exclude);

            contactRepository.searchContacts(null, null, null, null, null, exclude, page);
            contactRepository.findActiveForDropdown(null, null, exclude);
            contactRepository.countActiveContacts(null, null, exclude);

            companyRepository.searchCompanies(null, null, null, null, null, exclude, page);
            companyRepository.countActiveCompanies(null, exclude);

            dealRepository.searchDeals(null, null, null, null, null, exclude, page);
            dealRepository.aggregatePipelineByStage(null, exclude);

            followUpRepository.searchFollowUps(null, null, null, null, null, null, null, exclude, page);
            followUpRepository.findForCalendarRange(yesterday, tomorrow, null, null, exclude);
            taskRepository.searchTasks(null, null, null, null, null, null, null, null, null, exclude, page);
            taskRepository.findForCalendarRange(yesterday, tomorrow, null, null, exclude);
            taskRepository.countPendingTasks(null, null, exclude);
            taskRepository.getChatTaskCounts(now, null, null, exclude);

            meetingRepository.searchMeetings(null, null, null, null, null, null, null, null, null, null, exclude, 1L, page);
            meetingRepository.findForCalendarRange(yesterday, tomorrow, null, null, exclude, 1L);
            meetingRepository.getSummaryCounts(yesterday, tomorrow, null, null, exclude, 1L);
            meetingRepository.countScheduledUpcomingMeetings(now, null, null, exclude, 1L);
            meetingRepository.getChatMeetingCounts(now, null, null, exclude, 1L);

            activityRepository.searchActivities(null, null, null, null, null, null, null, null, null, null, null, exclude, page);
            activityRepository.getSummaryCounts(null, null, exclude);

            supportTicketRepository.searchTickets(null, null, null, null, null, null, null, null, exclude, page);
            supportTicketRepository.getSummaryCounts(now, null, null, exclude);
        }

        productRepository.countByIsActiveTrue();
        meetingRepository.findAllByIdInWithParticipants(java.util.List.of(1L));
        meetingRepository.findOverlappingOrganizerMeetings(1L, yesterday, tomorrow, null);
        reportQueryService.getEmployeePerformance(yesterday, tomorrow);
        reportQueryService.getBillingQuotationCounts(yesterday, tomorrow);
        reportQueryService.getBillingInvoiceSummary(yesterday, tomorrow);
    }
}
