package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.modules.module01_auth_user_management.dto.permission.PermissionResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.Permission;
import com.crm.backend.modules.module01_auth_user_management.mapper.RoleMapper;
import com.crm.backend.modules.module01_auth_user_management.repository.PermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionRepository permissionRepository;
    private final RoleMapper roleMapper;

    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions(String moduleName) {
        List<Permission> permissions = (moduleName == null || moduleName.isBlank())
                ? permissionRepository.findAllByOrderByModuleNameAscCodeAsc()
                : permissionRepository.findAllByModuleNameOrderByCodeAsc(moduleName.trim());

        return permissions.stream()
                .map(roleMapper::toPermissionResponse)
                .toList();
    }
}