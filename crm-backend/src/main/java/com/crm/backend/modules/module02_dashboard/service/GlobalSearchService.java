package com.crm.backend.modules.module02_dashboard.service;

import com.crm.backend.modules.module02_dashboard.dto.GlobalSearchResultResponse;
import com.crm.backend.modules.module03_lead_management.dto.LeadResponse;
import com.crm.backend.modules.module03_lead_management.service.LeadService;
import com.crm.backend.modules.module04_contact_management.dto.ContactResponse;
import com.crm.backend.modules.module04_contact_management.service.ContactService;
import com.crm.backend.modules.module05_company_management.dto.CompanyResponse;
import com.crm.backend.modules.module05_company_management.service.CompanyService;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealResponse;
import com.crm.backend.modules.module06_deal_pipeline.service.DealService;
import com.crm.backend.modules.module07_task_followup.dto.task.TaskResponse;
import com.crm.backend.modules.module07_task_followup.service.TaskService;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketResponse;
import com.crm.backend.modules.module12_support_ticket_management.service.SupportTicketService;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoiceResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.QuotationResponse;
import com.crm.backend.modules.module14_quotation_invoice.service.InvoiceService;
import com.crm.backend.modules.module14_quotation_invoice.service.QuotationService;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GlobalSearchService {

    private static final int PER_ENTITY_LIMIT = 3;

    private final LeadService leadService;
    private final ContactService contactService;
    private final CompanyService companyService;
    private final DealService dealService;
    private final TaskService taskService;
    private final SupportTicketService supportTicketService;
    private final InvoiceService invoiceService;
    private final QuotationService quotationService;

    @Transactional(readOnly = true)
    public List<GlobalSearchResultResponse> search(String query, int limit, CustomUserDetails actor) {
        if (query == null || query.trim().length() < 2) {
            return List.of();
        }
        String q = query.trim();
        int cap = Math.min(Math.max(limit, 1), 30);
        Pageable page = PageRequest.of(0, PER_ENTITY_LIMIT);
        List<GlobalSearchResultResponse> results = new ArrayList<>();

        for (LeadResponse lead : leadService.listLeads(q, null, null, null, null, false, page, actor).getContent()) {
            results.add(GlobalSearchResultResponse.builder()
                    .entityType("Lead")
                    .id(lead.getId())
                    .title(nonBlank(lead.getFullName(), "Lead #" + lead.getId()))
                    .subtitle(firstNonBlank(lead.getCompanyName(), lead.getEmail(), lead.getPhone(), "Lead"))
                    .badge(lead.getStatus() != null ? lead.getStatus().name() : null)
                    .route("/leads")
                    .searchTerm(nonBlank(lead.getFullName(), q))
                    .build());
        }

        for (ContactResponse contact : contactService.listContacts(q, null, false, page, actor).getContent()) {
            results.add(GlobalSearchResultResponse.builder()
                    .entityType("Contact")
                    .id(contact.getId())
                    .title(nonBlank(contact.getFullName(), "Contact #" + contact.getId()))
                    .subtitle(firstNonBlank(contact.getCompanyName(), contact.getEmail(), contact.getPhone(), "Contact"))
                    .badge(contact.getDesignation())
                    .route("/contacts")
                    .searchTerm(nonBlank(contact.getFullName(), q))
                    .build());
        }

        for (CompanyResponse company : companyService.listCompanies(q, null, null, true, null, page, actor).getContent()) {
            results.add(GlobalSearchResultResponse.builder()
                    .entityType("Company")
                    .id(company.getId())
                    .title(nonBlank(company.getName(), "Company #" + company.getId()))
                    .subtitle(firstNonBlank(company.getIndustry(), company.getCity(), company.getEmail(), "Company"))
                    .badge(company.getCompanySize() != null ? company.getCompanySize().name() : null)
                    .route("/companies")
                    .searchTerm(nonBlank(company.getName(), q))
                    .build());
        }

        for (DealResponse deal : dealService.listDeals(q, null, null, null, false, page, actor).getContent()) {
            results.add(GlobalSearchResultResponse.builder()
                    .entityType("Deal")
                    .id(deal.getId())
                    .title(nonBlank(deal.getName(), "Deal #" + deal.getId()))
                    .subtitle(firstNonBlank(deal.getCompanyName(), deal.getAssignedToName(), "Deal"))
                    .badge(deal.getStage() != null ? deal.getStage().name() : null)
                    .route("/deals")
                    .searchTerm(nonBlank(deal.getName(), q))
                    .build());
        }

        for (TaskResponse task : taskService.listTasks(q, null, null, null, null, null, false, page, actor).getContent()) {
            results.add(GlobalSearchResultResponse.builder()
                    .entityType("Task")
                    .id(task.getId())
                    .title(nonBlank(task.getTitle(), "Task #" + task.getId()))
                    .subtitle(firstNonBlank(task.getAssigneeName(), task.getContactName(), "Task"))
                    .badge(task.getStatus() != null ? task.getStatus().name() : null)
                    .route("/tasks")
                    .searchTerm(nonBlank(task.getTitle(), q))
                    .build());
        }

        for (TicketResponse ticket : supportTicketService.listTickets(q, null, null, null, null, false, page, actor).getContent()) {
            results.add(GlobalSearchResultResponse.builder()
                    .entityType("Ticket")
                    .id(ticket.getId())
                    .title(ticket.getTicketNumber() + " - " + nonBlank(ticket.getSubject(), "Support Ticket"))
                    .subtitle(firstNonBlank(ticket.getContactName(), ticket.getAssignedToName(), "Support Ticket"))
                    .badge(ticket.getStatus() != null ? ticket.getStatus().name() : null)
                    .route("/tickets")
                    .searchTerm(nonBlank(ticket.getTicketNumber(), q))
                    .build());
        }

        for (InvoiceResponse invoice : invoiceService.listInvoices(q, null, null, null, page).getContent()) {
            results.add(GlobalSearchResultResponse.builder()
                    .entityType("Invoice")
                    .id(invoice.getId())
                    .title(nonBlank(invoice.getInvoiceNumber(), "Invoice #" + invoice.getId()))
                    .subtitle(firstNonBlank(invoice.getCompanyName(), invoice.getDealName(), "Invoice"))
                    .badge(invoice.getStatus() != null ? invoice.getStatus().name() : null)
                    .route("/invoices")
                    .searchTerm(nonBlank(invoice.getInvoiceNumber(), q))
                    .build());
        }

        for (QuotationResponse quotation : quotationService.listQuotations(q, null, null, null, page).getContent()) {
            results.add(GlobalSearchResultResponse.builder()
                    .entityType("Quotation")
                    .id(quotation.getId())
                    .title(nonBlank(quotation.getQuotationNumber(), "Quotation #" + quotation.getId()))
                    .subtitle(firstNonBlank(quotation.getCompanyName(), quotation.getDealName(), "Quotation"))
                    .badge(quotation.getStatus() != null ? quotation.getStatus().name() : null)
                    .route("/quotations")
                    .searchTerm(nonBlank(quotation.getQuotationNumber(), q))
                    .build());
        }

        return results.size() > cap ? results.subList(0, cap) : results;
    }

    private String nonBlank(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value.trim() : fallback;
    }

    private String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate.trim();
            }
        }
        return "";
    }
}
