package com.crm.backend.modules.module12_support_ticket_management;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module12_support_ticket_management.dto.CreateTicketRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketCommentRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketResponse;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketStatusUpdateRequest;
import com.crm.backend.modules.module12_support_ticket_management.entity.SupportTicket;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketCategory;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketPriority;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import com.crm.backend.modules.module12_support_ticket_management.mapper.SupportTicketMapper;
import com.crm.backend.modules.module12_support_ticket_management.repository.SupportTicketRepository;
import com.crm.backend.modules.module12_support_ticket_management.repository.TicketCommentRepository;
import com.crm.backend.modules.module12_support_ticket_management.service.SupportTicketService;
import com.crm.backend.modules.module12_support_ticket_management.validation.SupportTicketValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupportTicketServiceTest {

    @Mock
    private SupportTicketRepository ticketRepository;
    @Mock
    private TicketCommentRepository commentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ContactRepository contactRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private SupportTicketService ticketService;
    private User agentUser;
    private CustomUserDetails agentPrincipal;

    @BeforeEach
    void setUp() {
        ticketService = new SupportTicketService(
                ticketRepository,
                commentRepository,
                userRepository,
                contactRepository,
                new SupportTicketMapper(),
                new SupportTicketValidator(),
                auditLogService,
                eventPublisher
        );

        Role repRole = new Role();
        repRole.setName(RoleName.EMPLOYEE);
        repRole.setHierarchyLevel(1);

        agentUser = new User();
        agentUser.setId(12L);
        agentUser.setFirstName("Kiran");
        agentUser.setLastName("Rao");
        agentUser.setEmail("kiran@crm.com");
        agentUser.setPasswordHash("hashed");
        agentUser.setRole(repRole);
        agentUser.setIsActive(true);
        agentUser.setTokenVersion(0);

        agentPrincipal = CustomUserDetails.from(agentUser);
    }

    @Test
    void createTicket_generatesTicketNumberAndUrgentSla() {
        CreateTicketRequest req = new CreateTicketRequest();
        req.setSubject("SSO login returning 500");
        req.setCategory(TicketCategory.TECHNICAL);
        req.setPriority(TicketPriority.URGENT);

        when(userRepository.findByIdWithDetails(12L)).thenReturn(Optional.of(agentUser));
        when(ticketRepository.save(any(SupportTicket.class))).thenAnswer(inv -> {
            SupportTicket t = inv.getArgument(0);
            t.setId(301L);
            return t;
        });

        TicketResponse res = ticketService.createTicket(req, agentPrincipal, "127.0.0.1");

        assertTrue(res.getTicketNumber().startsWith("TKT-"));
        assertEquals(TicketStatus.OPEN, res.getStatus());
        assertNotNull(res.getSlaDueAt());
        long hoursToSla = Duration.between(Instant.now(), res.getSlaDueAt()).toHours();
        assertTrue(hoursToSla >= 3 && hoursToSla <= 4);
    }

    @Test
    void updateStatus_throwsWhenMovingClosedDirectlyToInProgress() {
        SupportTicket closed = new SupportTicket();
        closed.setId(55L);
        closed.setTicketNumber("TKT-00055");
        closed.setStatus(TicketStatus.CLOSED);
        closed.setCreatedBy(agentUser);

        TicketStatusUpdateRequest req = new TicketStatusUpdateRequest();
        req.setStatus(TicketStatus.IN_PROGRESS);

        when(ticketRepository.findByIdWithDetails(55L)).thenReturn(Optional.of(closed));

        assertThrows(CrmException.class, () -> ticketService.updateStatus(55L, req, agentPrincipal, "127.0.0.1"));
    }

    @Test
    void addComment_setsFirstRespondedAtOnlyForPublicReplies() {
        SupportTicket ticket = new SupportTicket();
        ticket.setId(77L);
        ticket.setTicketNumber("TKT-00077");
        ticket.setSubject("Billing invoice question");
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setCreatedBy(agentUser);

        TicketCommentRequest internalNote = new TicketCommentRequest();
        internalNote.setBody("Checking Stripe ledger internally.");
        internalNote.setIsInternal(true);

        when(ticketRepository.findByIdWithDetails(77L)).thenReturn(Optional.of(ticket));
        when(userRepository.findByIdWithDetails(12L)).thenReturn(Optional.of(agentUser));
        when(ticketRepository.save(any(SupportTicket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponse afterInternal = ticketService.addComment(77L, internalNote, agentPrincipal, "127.0.0.1");
        assertNull(afterInternal.getFirstRespondedAt());

        TicketCommentRequest publicReply = new TicketCommentRequest();
        publicReply.setBody("Hi, we have sent your updated PDF invoice.");
        publicReply.setIsInternal(false);

        TicketResponse afterPublic = ticketService.addComment(77L, publicReply, agentPrincipal, "127.0.0.1");
        assertNotNull(afterPublic.getFirstRespondedAt());
        assertEquals(2, afterPublic.getComments().size());
    }
}