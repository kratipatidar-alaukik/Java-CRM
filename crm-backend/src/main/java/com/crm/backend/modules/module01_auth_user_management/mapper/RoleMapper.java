package com.crm.backend.modules.module01_auth_user_management.mapper;

import com.crm.backend.modules.module01_auth_user_management.dto.permission.PermissionResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.role.RoleResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.Permission;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class RoleMapper {

    public PermissionResponse toPermissionResponse(Permission permission) {
        if (permission == null) {
            return null;
        }
        return PermissionResponse.builder()
                .id(permission.getId())
                .code(permission.getCode())
                .moduleName(permission.getModuleName())
                .description(permission.getDescription())
                .build();
    }

    public RoleResponse toRoleResponse(Role role) {
        if (role == null) {
            return null;
        }

        List<PermissionResponse> permissions = role.getPermissions() == null
                ? List.of()
                : role.getPermissions().stream()
                        .sorted(Comparator.comparing(Permission::getModuleName)
                                .thenComparing(Permission::getCode))
                        .map(this::toPermissionResponse)
                        .toList();

        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .hierarchyLevel(role.getHierarchyLevel())
                .description(role.getDescription())
                .permissions(permissions)
                .build();
    }
}