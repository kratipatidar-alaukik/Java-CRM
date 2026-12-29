package com.crm.backend.modules.module04_contact_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.dto.ContactResponse;
import com.crm.backend.modules.module04_contact_management.dto.ContactSummaryResponse;
import com.crm.backend.modules.module04_contact_management.dto.CreateContactRequest;
import com.crm.backend.modules.module04_contact_management.dto.UpdateContactRequest;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.mapper.ContactMapper;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module04_contact_management.validation.ContactValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ContactService {

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;
    private final ContactValidator contactValidator;
    private final ContactMapper contactMapper;
    private final ContactActivityService contactActivityService;
    private final AuditLogService auditLogService;

    @Transactional
    public ContactResponse createContact(
            CreateContactRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        contactValidator.validateForCreate(request);

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User owner = resolveOwner(request.getOwnerId(), actor, actorUser);

        Contact contact = new Contact();
        contact.setFirstName(request.getFirstName().trim());
        contact.setLastName(request.getLastName().trim());
        contact.setEmail(request.getEmail().trim().toLowerCase());
        contact.setPhone(trimOrNull(request.getPhone()));
        contact.setDesignation(trimOrNull(request.getDesignation()));
        contact.setCompanyId(request.getCompanyId());
        contact.setCompanyName(trimOrNull(request.getCompanyName()));
        contact.setNotes(trimOrNull(request.getNotes()));
        contact.setOwner(owner);
        contact.setCreatedBy(actorUser);
        contact.setIsArchived(false);

        Contact saved = contactRepository.save(contact);

        auditLogService.log(
                actorUser,
                "CONTACT_CREATED",
                "Contact",
                saved.getId(),
                "{\"email\":\"" + saved.getEmail() + "\"}",
                ipAddress
        );

        return toEnrichedResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ContactResponse> listContacts(
            String search,
            Long companyId,
            Boolean isArchived,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long ownerScopeId = null;
        Long teamLeadScopeId = null;

        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            ownerScopeId = actor.getId();
        } else if (actor.getRoleName() == RoleName.TEAM_LEAD) {
            teamLeadScopeId = actor.getId();
        }

        String normalizedSearch = trimOrNull(search);
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Page<ContactResponse> page = contactRepository
                .searchContacts(normalizedSearch, companyId, isArchived, ownerScopeId, teamLeadScopeId, excludeSuperAdmin, pageable)
                .map(this::toEnrichedResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public List<ContactSummaryResponse> listContactSummaries(CustomUserDetails actor) {
        Long ownerScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        return contactRepository.findActiveForDropdown(ownerScopeId, teamLeadScopeId, excludeSuperAdmin).stream()
                .map(contactMapper::toSummaryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ContactResponse getContactById(Long id, CustomUserDetails actor) {
        Contact contact = contactRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Contact not found with id: " + id));
        assertCanAccessContact(actor, contact);
        return toEnrichedResponse(contact);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getLinkedEntities(Long id, CustomUserDetails actor) {
        Contact contact = contactRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Contact not found with id: " + id));
        assertCanAccessContact(actor, contact);
        return contactActivityService.getLinkedEntitiesSummary(id);
    }

    @Transactional
    public ContactResponse updateContact(
            Long id,
            UpdateContactRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Contact contact = contactRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Contact not found with id: " + id));
        assertCanAccessContact(actor, contact);

        contactValidator.validateForUpdate(id, request);

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        if (request.getOwnerId() != null) {
            User newOwner = resolveOwner(request.getOwnerId(), actor, actorUser);
            contact.setOwner(newOwner);
        }

        contact.setFirstName(request.getFirstName().trim());
        contact.setLastName(request.getLastName().trim());
        contact.setEmail(request.getEmail().trim().toLowerCase());
        contact.setPhone(trimOrNull(request.getPhone()));
        contact.setDesignation(trimOrNull(request.getDesignation()));
        contact.setCompanyId(request.getCompanyId());
        contact.setCompanyName(trimOrNull(request.getCompanyName()));
        contact.setNotes(trimOrNull(request.getNotes()));

        Contact saved = contactRepository.save(contact);

        auditLogService.log(
                actorUser,
                "CONTACT_UPDATED",
                "Contact",
                saved.getId(),
                "{\"email\":\"" + saved.getEmail() + "\"}",
                ipAddress
        );

        return toEnrichedResponse(saved);
    }

    @Transactional
    public ContactResponse archiveContact(Long id, CustomUserDetails actor, String ipAddress) {
        return setArchiveState(id, true, actor, ipAddress, "CONTACT_ARCHIVED");
    }

    @Transactional
    public ContactResponse restoreContact(Long id, CustomUserDetails actor, String ipAddress) {
        return setArchiveState(id, false, actor, ipAddress, "CONTACT_RESTORED");
    }

    private ContactResponse setArchiveState(
            Long id,
            boolean archived,
            CustomUserDetails actor,
            String ipAddress,
            String auditAction
    ) {
        Contact contact = contactRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Contact not found with id: " + id));
        assertCanAccessContact(actor, contact);

        if (Boolean.valueOf(archived).equals(contact.getIsArchived())) {
            throw CrmException.badRequest(archived ? "Contact is already archived" : "Contact is already active");
        }

        contact.setIsArchived(archived);
        Contact saved = contactRepository.save(contact);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        auditLogService.log(
                actorUser,
                auditAction,
                "Contact",
                saved.getId(),
                "{\"isArchived\":" + archived + "}",
                ipAddress
        );

        return toEnrichedResponse(saved);
    }

    private User resolveOwner(Long requestedOwnerId, CustomUserDetails actor, User actorUser) {
        if (requestedOwnerId == null) {
            return actorUser;
        }
        if (actor.getRoleName() == RoleName.EMPLOYEE && !requestedOwnerId.equals(actor.getId())) {
            throw CrmException.forbidden("Employees cannot assign contacts to other users");
        }

        User targetOwner = userRepository.findByIdWithDetails(requestedOwnerId)
                .orElseThrow(() -> CrmException.notFound("Owner user not found with id: " + requestedOwnerId));

        if (actor.getRoleName() != RoleName.SUPER_ADMIN && targetOwner.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You cannot assign contacts to a Super Admin");
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && !isSelfOrSubordinate(actor.getId(), targetOwner)) {
            throw CrmException.forbidden("Team Leads can only assign contacts to themselves or their team members");
        }
        return targetOwner;
    }

    private void assertCanAccessContact(CustomUserDetails actor, Contact contact) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        User owner = contact.getOwner();
        if (owner != null && owner.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("Super Admin contacts are restricted to Super Admin");
        }
        if (actor.getRoleName() == RoleName.ADMIN) {
            return;
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && isSelfOrSubordinate(actor.getId(), owner)) {
            return;
        }
        if (owner != null && actor.getId().equals(owner.getId())) {
            return;
        }
        throw CrmException.forbidden("You do not have permission to access this contact");
    }

    private boolean isSelfOrSubordinate(Long actorId, User targetUser) {
        if (targetUser == null) return false;
        if (actorId.equals(targetUser.getId())) return true;
        boolean directReport = targetUser.getManager() != null && actorId.equals(targetUser.getManager().getId());
        boolean teamMember = targetUser.getTeam() != null
                && targetUser.getTeam().getTeamLead() != null
                && actorId.equals(targetUser.getTeam().getTeamLead().getId());
        return directReport || teamMember;
    }

    private ContactResponse toEnrichedResponse(Contact contact) {
        long deals = contactActivityService.getDealCount(contact.getId());
        long activities = contactActivityService.getActivityCount(contact.getId());
        return contactMapper.toResponse(contact, deals, activities);
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}