package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.dto.role.RoleResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.role.UpdateRolePermissionsRequest;
import com.crm.backend.modules.module01_auth_user_management.entity.Permission;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.mapper.RoleMapper;
import com.crm.backend.modules.module01_auth_user_management.repository.PermissionRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.RoleRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final RoleMapper roleMapper;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAllWithPermissionsOrderByHierarchyLevelAsc().stream()
                .map(roleMapper::toRoleResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RoleResponse getRoleById(Long id) {
        Role role = roleRepository.findByIdWithPermissions(id)
                .orElseThrow(() -> CrmException.notFound("Role not found with id: " + id));
        return roleMapper.toRoleResponse(role);
    }

    @Transactional
    public RoleResponse updateRolePermissions(
            Long roleId,
            UpdateRolePermissionsRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Role role = roleRepository.findByIdWithPermissions(roleId)
                .orElseThrow(() -> CrmException.notFound("Role not found with id: " + roleId));

        if (role.getName() == RoleName.SUPER_ADMIN) {
            throw CrmException.badRequest("SUPER_ADMIN permissions cannot be modified");
        }

        Set<Long> requestedIds = request.getPermissionIds();
        List<Permission> permissions = requestedIds.isEmpty()
                ? List.of()
                : permissionRepository.findByIdIn(requestedIds);

        if (permissions.size() != requestedIds.size()) {
            throw CrmException.badRequest("One or more permission IDs do not exist");
        }

        role.getPermissions().clear();
        role.getPermissions().addAll(new HashSet<>(permissions));
        Role saved = roleRepository.save(role);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        auditLogService.log(
                actorUser,
                "ROLE_PERMISSIONS_UPDATED",
                "Role",
                saved.getId(),
                "{\"role\":\"" + saved.getName() + "\",\"permissionCount\":" + saved.getPermissions().size() + "}",
                ipAddress
        );

        return roleMapper.toRoleResponse(saved);
    }
}