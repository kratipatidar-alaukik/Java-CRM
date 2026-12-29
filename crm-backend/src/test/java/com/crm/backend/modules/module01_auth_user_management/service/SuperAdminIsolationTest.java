package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.dto.role.RoleResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.mapper.AuditLogMapper;
import com.crm.backend.modules.module01_auth_user_management.mapper.LoginHistoryMapper;
import com.crm.backend.modules.module01_auth_user_management.mapper.RoleMapper;
import com.crm.backend.modules.module01_auth_user_management.mapper.UserMapper;
import com.crm.backend.modules.module01_auth_user_management.repository.AuditLogRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.LoginHistoryRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.PermissionRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.RoleRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.TeamRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module03_lead_management.service.LeadService;
import com.crm.backend.modules.module09_activity_management.entity.Activity;
import com.crm.backend.modules.module09_activity_management.entity.ActivityType;
import com.crm.backend.modules.module09_activity_management.mapper.ActivityMapper;
import com.crm.backend.modules.module09_activity_management.repository.ActivityRepository;
import com.crm.backend.modules.module09_activity_management.service.ActivityService;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SuperAdminIsolationTest {

    @Mock private RoleRepository roleRepository;
    @Mock private PermissionRepository permissionRepository;
    @Mock private UserRepository userRepository;
    @Mock private TeamRepository teamRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private LoginHistoryRepository loginHistoryRepository;
    @Mock private ActivityRepository activityRepository;
    @Mock private LeadRepository leadRepository;

    @Test
    void nonSuperAdminCannotListOrFetchSuperAdminRole() {
        RoleMapper roleMapper = new RoleMapper();
        AuditLogService auditLogService = new AuditLogService(auditLogRepository, new AuditLogMapper());
        RoleService roleService = new RoleService(roleRepository, permissionRepository, userRepository, roleMapper, auditLogService);

        Role superRole = makeRole(1L, RoleName.SUPER_ADMIN, 1);
        Role adminRole = makeRole(2L, RoleName.ADMIN, 2);
        CustomUserDetails adminActor = CustomUserDetails.from(makeUser(20L, adminRole));
        CustomUserDetails superActor = CustomUserDetails.from(makeUser(1L, superRole));

        when(roleRepository.findAllWithPermissionsOrderByHierarchyLevelAsc()).thenReturn(List.of(superRole, adminRole));
        when(roleRepository.findByIdWithPermissions(1L)).thenReturn(Optional.of(superRole));

        List<RoleResponse> adminVisibleRoles = roleService.listRoles(adminActor);
        assertEquals(1, adminVisibleRoles.size());
        assertFalse(adminVisibleRoles.stream().anyMatch(r -> r.getName() == RoleName.SUPER_ADMIN));

        List<RoleResponse> superVisibleRoles = roleService.listRoles(superActor);
        assertEquals(2, superVisibleRoles.size());
        assertTrue(superVisibleRoles.stream().anyMatch(r -> r.getName() == RoleName.SUPER_ADMIN));

        CrmException ex = assertThrows(CrmException.class, () -> roleService.getRoleById(1L, adminActor));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertEquals(RoleName.SUPER_ADMIN, roleService.getRoleById(1L, superActor).getName());
    }

    @Test
    void adminUserListingExcludesSuperAdminAccounts() {
        UserService userService = new UserService(
                userRepository, roleRepository, teamRepository, null, null, new UserMapper(), null
        );
        User admin = makeUser(20L, makeRole(2L, RoleName.ADMIN, 2));
        User superAdmin = makeUser(1L, makeRole(1L, RoleName.SUPER_ADMIN, 1));

        when(userRepository.searchUsers(isNull(), isNull(), eq(true), isNull(), isNull(), isNull(), any()))
                .thenReturn(Page.empty());
        when(userRepository.searchUsers(isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), any()))
                .thenReturn(Page.empty());

        PageRequest page = PageRequest.of(0, 20);
        userService.listUsers(null, null, null, null, null, page, CustomUserDetails.from(admin));
        verify(userRepository).searchUsers(isNull(), isNull(), eq(true), isNull(), isNull(), isNull(), eq(page));

        userService.listUsers(null, null, null, null, null, page, CustomUserDetails.from(superAdmin));
        verify(userRepository).searchUsers(isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), eq(page));
    }

    @Test
    void adminCannotAccessSuperAdminActivityOrLead() {
        User superUser = makeUser(1L, makeRole(1L, RoleName.SUPER_ADMIN, 1));
        User adminUser = makeUser(20L, makeRole(2L, RoleName.ADMIN, 2));
        CustomUserDetails adminActor = CustomUserDetails.from(adminUser);
        CustomUserDetails superActor = CustomUserDetails.from(superUser);

        Activity activity = new Activity();
        activity.setId(50L);
        activity.setActivityType(ActivityType.CALL);
        activity.setSubject("Confidential Super Admin Call");
        activity.setOccurredAt(Instant.now());
        activity.setPerformedBy(superUser);

        ActivityService activityService = new ActivityService(
                activityRepository, null, userRepository, null, null, null, new ActivityMapper(), null, null
        );
        when(activityRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(activity));

        CrmException activityEx = assertThrows(
                CrmException.class,
                () -> activityService.getActivityById(50L, adminActor)
        );
        assertEquals(HttpStatus.FORBIDDEN, activityEx.getStatus());
        assertEquals(50L, activityService.getActivityById(50L, superActor).getId());

        Lead lead = new Lead();
        lead.setId(77L);
        lead.setFirstName("VIP");
        lead.setLastName("Client");
        lead.setAssignedTo(superUser);
        lead.setCreatedBy(superUser);

        LeadService leadService = new LeadService(
                leadRepository, null, userRepository, null, null, null, null, null
        );
        assertThrows(CrmException.class, () -> leadService.assertCanAccessLead(adminActor, lead));
        leadService.assertCanAccessLead(superActor, lead);
    }

    private Role makeRole(Long id, RoleName name, int level) {
        Role role = new Role();
        role.setId(id);
        role.setName(name);
        role.setHierarchyLevel(level);
        role.setPermissions(Set.of());
        return role;
    }

    private User makeUser(Long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setFirstName(role.getName().name());
        user.setLastName("User");
        user.setEmail(role.getName().name().toLowerCase() + id + "@crm.com");
        user.setPasswordHash("hashed");
        user.setIsActive(true);
        user.setRole(role);
        return user;
    }
}
