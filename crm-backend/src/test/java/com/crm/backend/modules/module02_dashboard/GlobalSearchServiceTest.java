package com.crm.backend.modules.module02_dashboard;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module02_dashboard.dto.GlobalSearchResultResponse;
import com.crm.backend.modules.module02_dashboard.service.GlobalSearchService;
import com.crm.backend.modules.module03_lead_management.dto.LeadResponse;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module03_lead_management.service.LeadService;
import com.crm.backend.modules.module04_contact_management.dto.ContactResponse;
import com.crm.backend.modules.module04_contact_management.service.ContactService;
import com.crm.backend.modules.module05_company_management.dto.CompanyResponse;
import com.crm.backend.modules.module05_company_management.service.CompanyService;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealResponse;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import com.crm.backend.modules.module06_deal_pipeline.service.DealService;
import com.crm.backend.modules.module07_task_followup.dto.task.TaskResponse;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import com.crm.backend.modules.module07_task_followup.service.TaskService;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketResponse;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import com.crm.backend.modules.module12_support_ticket_management.service.SupportTicketService;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoiceResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.QuotationResponse;
import com.crm.backend.modules.module14_quotation_invoice.service.InvoiceService;
import com.crm.backend.modules.module14_quotation_invoice.service.QuotationService;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalSearchServiceTest {

    @Mock private LeadService leadService;
    @Mock private ContactService contactService;
    @Mock private CompanyService companyService;
    @Mock private DealService dealService;
    @Mock private TaskService taskService;
    @Mock private SupportTicketService supportTicketService;
    @Mock private InvoiceService invoiceService;
    @Mock private QuotationService quotationService;

    @InjectMocks
    private GlobalSearchService globalSearchService;

    @Test
    void returnsEmptyListWhenQueryIsShorterThanTwoCharacters() {
        CustomUserDetails actor = makeActor();
        List<GlobalSearchResultResponse> results = globalSearchService.search("a", 20, actor);
        assertTrue(results.isEmpty());
        verifyNoInteractions(leadService, contactService, companyService, dealService);
    }

    @Test
    void aggregatesResultsAcrossModulesAndRespectsLimit() {
        CustomUserDetails actor = makeActor();

        LeadResponse lead = LeadResponse.builder()
                .id(1L)
                .fullName("Acme Prospect")
                .companyName("Acme Corp")
                .status(LeadStatus.QUALIFIED)
                .build();
        DealResponse deal = DealResponse.builder()
                .id(2L)
                .name("Acme Cloud Renewal")
                .companyName("Acme Corp")
                .stage(DealStage.PROPOSAL)
                .build();
        TaskResponse task = TaskResponse.builder()
                .id(3L)
                .title("Call Acme CTO")
                .assigneeName("Rep User")
                .status(TaskStatus.PENDING)
                .build();
        TicketResponse ticket = TicketResponse.builder()
                .id(4L)
                .ticketNumber("TKT-101")
                .subject("Acme SSO issue")
                .status(TicketStatus.OPEN)
                .build();

        when(leadService.listLeads(eq("Acme"), isNull(), isNull(), isNull(), isNull(), eq(false), any(), eq(actor)))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.of(lead))));
        when(contactService.listContacts(eq("Acme"), isNull(), eq(false), any(), eq(actor)))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.<ContactResponse>of())));
        when(companyService.listCompanies(eq("Acme"), isNull(), isNull(), eq(true), isNull(), any(), eq(actor)))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.<CompanyResponse>of())));
        when(dealService.listDeals(eq("Acme"), isNull(), isNull(), isNull(), eq(false), any(), eq(actor)))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.of(deal))));
        when(taskService.listTasks(eq("Acme"), isNull(), isNull(), isNull(), isNull(), isNull(), eq(false), any(), eq(actor)))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.of(task))));
        when(supportTicketService.listTickets(eq("Acme"), isNull(), isNull(), isNull(), isNull(), eq(false), any(), eq(actor)))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.of(ticket))));
        when(invoiceService.listInvoices(eq("Acme"), isNull(), isNull(), isNull(), any()))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.<InvoiceResponse>of())));
        when(quotationService.listQuotations(eq("Acme"), isNull(), isNull(), isNull(), any()))
                .thenReturn(PagedResponse.from(new PageImpl<>(List.<QuotationResponse>of())));

        List<GlobalSearchResultResponse> results = globalSearchService.search(" Acme ", 3, actor);

        assertEquals(3, results.size());
        assertEquals("Lead", results.get(0).getEntityType());
        assertEquals("/leads", results.get(0).getRoute());
        assertEquals("Deal", results.get(1).getEntityType());
        assertEquals("Task", results.get(2).getEntityType());
    }

    private CustomUserDetails makeActor() {
        Role role = new Role();
        role.setId(4L);
        role.setName(RoleName.EMPLOYEE);
        role.setHierarchyLevel(4);
        role.setPermissions(Set.of());

        User user = new User();
        user.setId(10L);
        user.setFirstName("Rep");
        user.setLastName("User");
        user.setEmail("rep@crm.com");
        user.setPasswordHash("hashed");
        user.setIsActive(true);
        user.setRole(role);
        return CustomUserDetails.from(user);
    }
}
