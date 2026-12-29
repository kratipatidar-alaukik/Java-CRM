package com.crm.backend.modules.module12_support_ticket_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module12_support_ticket_management.dto.CreateTicketRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketAssignRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketCommentRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketResponse;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketStatusUpdateRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketSummaryResponse;
import com.crm.backend.modules.module12_support_ticket_management.dto.UpdateTicketRequest;
import com.crm.backend.modules.module12_support_ticket_management.entity.SupportTicket;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketCategory;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketComment;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketPriority;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketSource;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import com.crm.backend.modules.module12_support_ticket_management.mapper.SupportTicketMapper;
import com.crm.backend.modules.module12_support_ticket_management.repository.SupportTicketRepository;
import com.crm.backend.modules.module12_support_ticket_management.repository.TicketCommentRepository;
import com.crm.backend.modules.module12_support_ticket_management.validation.SupportTicketValidator;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SupportTicketService {

    private final SupportTicketRepository ticketRepository;
    private final TicketCommentRepository commentRepository;
    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final SupportTicketMapper ticketMapper;
    private final SupportTicketValidator ticketValidator;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request, CustomUserDetails actor, String ipAddress) {
        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User assignedTo = resolveAssignee(request.getAssignedToId(), actor);
        Contact contact = resolveContact(request.getContactId());
        Instant now = Instant.now();

        SupportTicket ticket = new SupportTicket();
        ticket.setTicketNumber("TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        ticket.setSubject(request.getSubject().trim());
        ticket.setDescription(trimOrNull(request.getDescription()));
        ticket.setCategory(request.getCategory() != null ? request.getCategory() : TicketCategory.GENERAL);
        ticket.setPriority(request.getPriority() != null ? request.getPriority() : TicketPriority.MEDIUM);
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setSource(request.getSource() != null ? request.getSource() : TicketSource.PORTAL);
        ticket.setSlaDueAt(request.getSlaDueAt() != null
                ? request.getSlaDueAt()
                : ticketValidator.computeDefaultSla(ticket.getPriority(), now));
        ticket.setContact(contact);
        ticket.setCompanyId(request.getCompanyId());
        ticket.setDealId(request.getDealId());
        ticket.setAssignedTo(assignedTo);
        ticket.setCreatedBy(actorUser);

        SupportTicket saved = ticketRepository.save(ticket);
        if (assignedTo != null && !assignedTo.getId().equals(actorUser.getId())) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    assignedTo.getId(),
                    "New Ticket Assigned",
                    actorUser.getFullName() + " assigned " + saved.getTicketNumber() + " (" + saved.getSubject() + ")",
                    NotificationType.TICKET_UPDATED,
                    "SupportTicket",
                    saved.getId()
            ));
        }
        auditLogService.log(
                actorUser,
                "TICKET_CREATED",
                "SupportTicket",
                saved.getId(),
                "{\"ticketNumber\":\"" + saved.getTicketNumber() + "\"}",
                ipAddress
        );

        return ticketMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<TicketResponse> listTickets(
            String search,
            TicketStatus status,
            TicketPriority priority,
            TicketCategory category,
            Long contactId,
            boolean slaBreachedOnly,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Page<TicketResponse> page = ticketRepository.searchTickets(
                trimOrNull(search),
                status,
                priority,
                category,
                contactId,
                slaBreachedOnly ? Instant.now() : null,
                userScopeId,
                teamLeadScopeId,
                excludeSuperAdmin,
                pageable
        ).map(ticketMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicketById(Long id, CustomUserDetails actor) {
        SupportTicket ticket = ticketRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found with id: " + id));
        assertCanAccess(actor, ticket);
        return ticketMapper.toResponse(ticket);
    }

    @Transactional
    public TicketResponse updateTicket(
            Long id,
            UpdateTicketRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        SupportTicket ticket = ticketRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found with id: " + id));

        assertCanAccess(actor, ticket);
        ticketValidator.validateStatusTransition(ticket.getStatus(), request.getStatus());

        ticket.setSubject(request.getSubject().trim());
        ticket.setDescription(trimOrNull(request.getDescription()));
        ticket.setCategory(request.getCategory());
        ticket.setPriority(request.getPriority());
        ticket.setSource(request.getSource());
        if (request.getSlaDueAt() != null) {
            ticket.setSlaDueAt(request.getSlaDueAt());
        }
        if (request.getResolutionNotes() != null) {
            ticket.setResolutionNotes(trimOrNull(request.getResolutionNotes()));
        }
        ticket.setContact(resolveContact(request.getContactId()));
        ticket.setCompanyId(request.getCompanyId());
        ticket.setDealId(request.getDealId());

        if (request.getAssignedToId() != null) {
            ticket.setAssignedTo(resolveAssignee(request.getAssignedToId(), actor));
        }

        applyStatusLifecycle(ticket, request.getStatus());

        SupportTicket saved = ticketRepository.save(ticket);
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "TICKET_UPDATED",
                "SupportTicket",
                saved.getId(),
                "{\"status\":\"" + saved.getStatus() + "\"}",
                ipAddress
        );

        return ticketMapper.toResponse(saved);
    }

    @Transactional
    public TicketResponse updateStatus(
            Long id,
            TicketStatusUpdateRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        SupportTicket ticket = ticketRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found with id: " + id));

        assertCanAccess(actor, ticket);
        ticketValidator.validateStatusTransition(ticket.getStatus(), request.getStatus());

        applyStatusLifecycle(ticket, request.getStatus());
        if (request.getResolutionNotes() != null) {
            ticket.setResolutionNotes(trimOrNull(request.getResolutionNotes()));
        }

        SupportTicket saved = ticketRepository.save(ticket);
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        notifyTicketParties(saved, actorUser, "Ticket Status Updated",
                actorUser.getFullName() + " changed " + saved.getTicketNumber() + " to " + saved.getStatus());
        auditLogService.log(
                actorUser,
                "TICKET_STATUS_UPDATED",
                "SupportTicket",
                saved.getId(),
                "{\"status\":\"" + saved.getStatus() + "\"}",
                ipAddress
        );

        return ticketMapper.toResponse(saved);
    }

    @Transactional
    public TicketResponse assignTicket(
            Long id,
            TicketAssignRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        SupportTicket ticket = ticketRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found with id: " + id));

        assertCanAccess(actor, ticket);
        User assignee = resolveAssignee(request.getAssignedToId(), actor);
        ticket.setAssignedTo(assignee);

        SupportTicket saved = ticketRepository.save(ticket);
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        if (assignee != null && !assignee.getId().equals(actorUser.getId())) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    assignee.getId(),
                    "Ticket Assigned",
                    actorUser.getFullName() + " assigned " + saved.getTicketNumber() + " to you",
                    NotificationType.TICKET_UPDATED,
                    "SupportTicket",
                    saved.getId()
            ));
        }
        auditLogService.log(
                actorUser,
                "TICKET_ASSIGNED",
                "SupportTicket",
                saved.getId(),
                "{\"assignedToId\":" + request.getAssignedToId() + "}",
                ipAddress
        );

        return ticketMapper.toResponse(saved);
    }

    @Transactional
    public TicketResponse addComment(
            Long ticketId,
            TicketCommentRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        SupportTicket ticket = ticketRepository.findByIdWithDetails(ticketId)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found with id: " + ticketId));

        assertCanAccess(actor, ticket);

        User author = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        boolean isInternal = Boolean.TRUE.equals(request.getIsInternal());
        if (!isInternal && ticket.getFirstRespondedAt() == null) {
            ticket.setFirstRespondedAt(Instant.now());
        }

        TicketComment comment = new TicketComment();
        comment.setAuthor(author);
        comment.setBody(request.getBody().trim());
        comment.setIsInternal(isInternal);
        ticket.addComment(comment);

        SupportTicket saved = ticketRepository.save(ticket);
        notifyTicketParties(
                saved,
                author,
                isInternal ? "New Ticket Internal Note" : "New Ticket Reply",
                author.getFullName() + " commented on " + saved.getTicketNumber()
        );
        auditLogService.log(
                author,
                "TICKET_COMMENT_ADDED",
                "SupportTicket",
                saved.getId(),
                "{\"isInternal\":" + isInternal + "}",
                ipAddress
        );

        return ticketMapper.toResponse(saved);
    }

    @Transactional
    public TicketResponse deleteComment(
            Long ticketId,
            Long commentId,
            CustomUserDetails actor,
            String ipAddress
    ) {
        SupportTicket ticket = ticketRepository.findByIdWithDetails(ticketId)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found with id: " + ticketId));

        TicketComment comment = commentRepository.findByIdAndTicketId(commentId, ticketId)
                .orElseThrow(() -> CrmException.notFound("Ticket comment not found"));

        boolean isAdmin = actor.getRoleName() == RoleName.SUPER_ADMIN || actor.getRoleName() == RoleName.ADMIN;
        boolean isAuthor = comment.getAuthor() != null && actor.getId().equals(comment.getAuthor().getId());
        if (!isAdmin && !isAuthor) {
            throw CrmException.forbidden("You do not have permission to delete this comment");
        }

        ticket.getComments().remove(comment);
        commentRepository.delete(comment);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "TICKET_COMMENT_DELETED",
                "SupportTicket",
                ticketId,
                "{\"commentId\":" + commentId + "}",
                ipAddress
        );

        SupportTicket refreshed = ticketRepository.findByIdWithDetails(ticketId)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found with id: " + ticketId));
        return ticketMapper.toResponse(refreshed);
    }

    @Transactional
    public void deleteTicket(Long id, CustomUserDetails actor, String ipAddress) {
        SupportTicket ticket = ticketRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found with id: " + id));

        assertCanAccess(actor, ticket);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        ticketRepository.delete(ticket);

        auditLogService.log(
                actorUser,
                "TICKET_DELETED",
                "SupportTicket",
                id,
                "{\"ticketNumber\":\"" + ticket.getTicketNumber() + "\"}",
                ipAddress
        );
    }

    @Transactional(readOnly = true)
    public TicketSummaryResponse getSummary(CustomUserDetails actor) {
        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Object[] raw = ticketRepository.getSummaryCounts(Instant.now(), userScopeId, teamLeadScopeId, excludeSuperAdmin);
        Object[] counts = (raw != null && raw.length == 1 && raw[0] instanceof Object[])
                ? (Object[]) raw[0]
                : raw;

        return TicketSummaryResponse.builder()
                .totalTickets(toLong(counts, 0))
                .openTickets(toLong(counts, 1))
                .inProgressTickets(toLong(counts, 2))
                .resolvedTickets(toLong(counts, 3))
                .slaBreachedTickets(toLong(counts, 4))
                .build();
    }

    private void applyStatusLifecycle(SupportTicket ticket, TicketStatus nextStatus) {
        ticket.setStatus(nextStatus);
        Instant now = Instant.now();
        if (nextStatus == TicketStatus.RESOLVED) {
            if (ticket.getResolvedAt() == null) ticket.setResolvedAt(now);
        } else if (nextStatus == TicketStatus.CLOSED) {
            if (ticket.getResolvedAt() == null) ticket.setResolvedAt(now);
            if (ticket.getClosedAt() == null) ticket.setClosedAt(now);
        } else if (nextStatus == TicketStatus.REOPENED || nextStatus == TicketStatus.OPEN || nextStatus == TicketStatus.IN_PROGRESS) {
            ticket.setClosedAt(null);
            if (nextStatus == TicketStatus.REOPENED) {
                ticket.setResolvedAt(null);
            }
        }
    }

    private User resolveAssignee(Long assignedToId, CustomUserDetails actor) {
        if (assignedToId == null) {
            return null;
        }
        if (actor.getRoleName() == RoleName.EMPLOYEE && !assignedToId.equals(actor.getId())) {
            throw CrmException.forbidden("Employees cannot assign tickets to other agents");
        }
        User assignee = userRepository.findByIdWithDetails(assignedToId)
                .orElseThrow(() -> CrmException.notFound("Assignee user not found"));
        if (actor.getRoleName() != RoleName.SUPER_ADMIN && assignee.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You cannot assign support tickets to a Super Admin");
        }
        return assignee;
    }

    private Contact resolveContact(Long contactId) {
        if (contactId == null) return null;
        return contactRepository.findByIdWithDetails(contactId)
                .orElseThrow(() -> CrmException.notFound("Contact not found"));
    }

    private void assertCanAccess(CustomUserDetails actor, SupportTicket ticket) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        User assignee = ticket.getAssignedTo();
        User creator = ticket.getCreatedBy();
        if ((assignee != null && assignee.getRoleName() == RoleName.SUPER_ADMIN)
                || (assignee == null && creator != null && creator.getRoleName() == RoleName.SUPER_ADMIN)) {
            throw CrmException.forbidden("Super Admin support tickets are restricted to Super Admin");
        }
        if (actor.getRoleName() == RoleName.ADMIN) {
            return;
        }
        if ((assignee != null && actor.getId().equals(assignee.getId()))
                || (creator != null && actor.getId().equals(creator.getId()))) {
            return;
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD) {
            if (isManagedBy(actor.getId(), assignee) || isManagedBy(actor.getId(), creator)) {
                return;
            }
        }
        throw CrmException.forbidden("You do not have permission to access this ticket");
    }

    private boolean isManagedBy(Long teamLeadId, User user) {
        if (user == null) return false;
        boolean direct = user.getManager() != null && teamLeadId.equals(user.getManager().getId());
        boolean team = user.getTeam() != null && user.getTeam().getTeamLead() != null
                && teamLeadId.equals(user.getTeam().getTeamLead().getId());
        return direct || team;
    }

    private long toLong(Object[] row, int index) {
        if (row == null || index >= row.length || row[index] == null) return 0L;
        return ((Number) row[index]).longValue();
    }

    private void notifyTicketParties(SupportTicket ticket, User actorUser, String title, String message) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (ticket.getAssignedTo() != null && !ticket.getAssignedTo().getId().equals(actorUser.getId())) {
            recipients.add(ticket.getAssignedTo().getId());
        }
        if (ticket.getCreatedBy() != null && !ticket.getCreatedBy().getId().equals(actorUser.getId())) {
            recipients.add(ticket.getCreatedBy().getId());
        }
        for (Long userId : recipients) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    userId,
                    title,
                    message,
                    NotificationType.TICKET_UPDATED,
                    "SupportTicket",
                    ticket.getId()
            ));
        }
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}