package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.dto.user.CreateUserRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.user.UpdateUserStatusRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.user.UserResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.mapper.UserMapper;
import com.crm.backend.modules.module01_auth_user_management.repository.RoleRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.TeamRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.security.authorization.HierarchyAccessService;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private TeamRepository teamRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private HierarchyAccessService hierarchyAccessService;
    @Spy  private UserMapper userMapper = new UserMapper();
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private UserService userService;

    @Test
    void createUserDuplicateEmailThrowsConflict() {
        CustomUserDetails actor = CustomUserDetails.from(makeUser(1L, RoleName.SUPER_ADMIN));
        CreateUserRequest req = new CreateUserRequest();
        req.setFirstName("Aarav");
        req.setLastName("Sharma");
        req.setEmail("duplicate@crm.com");
        req.setPassword("Password@123");
        req.setRole(RoleName.ADMIN);

        when(userRepository.existsByEmailIgnoreCase("duplicate@crm.com")).thenReturn(true);

        CrmException ex = assertThrows(
                CrmException.class,
                () -> userService.createUser(req, actor, "127.0.0.1")
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void deactivateUserIncrementsTokenVersion() {
        User superAdmin = makeUser(1L, RoleName.SUPER_ADMIN);
        User admin = makeUser(2L, RoleName.ADMIN);
        CustomUserDetails actor = CustomUserDetails.from(superAdmin);

        UpdateUserStatusRequest req = new UpdateUserStatusRequest();
        req.setIsActive(false);

        when(userRepository.findByIdWithDetails(2L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(1L)).thenReturn(Optional.of(superAdmin));
        when(userRepository.save(admin)).thenReturn(admin);

        UserResponse response = userService.updateUserStatus(2L, req, actor, "127.0.0.1");

        assertFalse(response.getIsActive());
        assertEquals(1, admin.getTokenVersion());
    }

    @Test
    void cannotDeactivateOwnAccount() {
        CustomUserDetails actor = CustomUserDetails.from(makeUser(1L, RoleName.SUPER_ADMIN));
        UpdateUserStatusRequest req = new UpdateUserStatusRequest();
        req.setIsActive(false);

        CrmException ex = assertThrows(
                CrmException.class,
                () -> userService.updateUserStatus(1L, req, actor, "127.0.0.1")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    private User makeUser(Long id, RoleName roleName) {
        Role role = new Role();
        role.setId((long) roleName.getHierarchyLevel());
        role.setName(roleName);
        role.setHierarchyLevel(roleName.getHierarchyLevel());

        User u = new User();
        u.setId(id);
        u.setFirstName(roleName.name());
        u.setLastName("User");
        u.setEmail(roleName.name().toLowerCase() + id + "@crm.com");
        u.setPasswordHash("encoded");
        u.setRole(role);
        u.setIsActive(true);
        u.setTokenVersion(0);
        return u;
    }
}