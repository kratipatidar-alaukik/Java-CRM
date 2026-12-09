package com.crm.backend.modules.module04_contact_management;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.dto.ContactResponse;
import com.crm.backend.modules.module04_contact_management.dto.CreateContactRequest;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.mapper.ContactMapper;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module04_contact_management.service.ContactActivityService;
import com.crm.backend.modules.module04_contact_management.service.ContactService;
import com.crm.backend.modules.module04_contact_management.validation.ContactValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

    @Mock private ContactRepository contactRepository;
    @Mock private UserRepository userRepository;
    @Mock private ContactValidator contactValidator;
    @Spy  private ContactMapper contactMapper = new ContactMapper();
    @Spy  private ContactActivityService contactActivityService = new ContactActivityService();
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private ContactService contactService;

    @Test
    void createContactAssignsCurrentUserAsOwnerByDefault() {
        User employee = makeUser(10L, RoleName.EMPLOYEE, "rep@crm.com");
        CustomUserDetails actor = CustomUserDetails.from(employee);

        CreateContactRequest req = new CreateContactRequest();
        req.setFirstName("Priya");
        req.setLastName("Nair");
        req.setEmail("priya@acme.com");
        req.setDesignation("VP Procurement");
        req.setCompanyName("Acme Corp");

        when(userRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(employee));
        when(contactRepository.save(any(Contact.class))).thenAnswer(inv -> {
            Contact c = inv.getArgument(0);
            c.setId(101L);
            return c;
        });

        ContactResponse res = contactService.createContact(req, actor, "127.0.0.1");

        assertEquals(101L, res.getId());
        assertEquals("priya@acme.com", res.getEmail());
        assertEquals(10L, res.getOwnerId());
        assertFalse(res.getIsArchived());
    }

    @Test
    void employeeCannotViewAnotherEmployeesContact() {
        User owner = makeUser(10L, RoleName.EMPLOYEE, "rep1@crm.com");
        User otherRep = makeUser(11L, RoleName.EMPLOYEE, "rep2@crm.com");
        CustomUserDetails otherActor = CustomUserDetails.from(otherRep);

        Contact contact = new Contact();
        contact.setId(55L);
        contact.setFirstName("Rohan");
        contact.setLastName("Mehta");
        contact.setEmail("rohan@client.com");
        contact.setOwner(owner);
        contact.setCreatedBy(owner);

        when(contactRepository.findByIdWithDetails(55L)).thenReturn(Optional.of(contact));

        CrmException ex = assertThrows(
                CrmException.class,
                () -> contactService.getContactById(55L, otherActor)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    private User makeUser(Long id, RoleName roleName, String email) {
        Role role = new Role();
        role.setId((long) roleName.getHierarchyLevel());
        role.setName(roleName);
        role.setHierarchyLevel(roleName.getHierarchyLevel());
        role.setPermissions(Set.of());

        User user = new User();
        user.setId(id);
        user.setFirstName("Test");
        user.setLastName("User");
        user.setEmail(email);
        user.setPasswordHash("hashed");
        user.setRole(role);
        user.setIsActive(true);
        user.setTokenVersion(0);
        return user;
    }
}