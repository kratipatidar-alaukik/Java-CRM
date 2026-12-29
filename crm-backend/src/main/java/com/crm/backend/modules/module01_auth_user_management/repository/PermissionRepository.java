package com.crm.backend.modules.module01_auth_user_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {

    Optional<Permission> findByCode(String code);

    List<Permission> findAllByModuleNameOrderByCodeAsc(String moduleName);

    List<Permission> findAllByOrderByModuleNameAscCodeAsc();

    List<Permission> findByCodeIn(Collection<String> codes);

    List<Permission> findByIdIn(Collection<Long> ids);
}