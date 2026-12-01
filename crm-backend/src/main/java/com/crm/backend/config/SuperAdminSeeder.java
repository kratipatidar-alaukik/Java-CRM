package com.crm.backend.config;

import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.RoleRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class SuperAdminSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SuperAdminProperties superAdminProperties;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.countByRoleName(RoleName.SUPER_ADMIN) > 0) {
            log.debug("Super Admin already exists; skipping seeding.");
            return;
        }

        Role superAdminRole = roleRepository.findByName(RoleName.SUPER_ADMIN)
                .orElseThrow(() -> new IllegalStateException(
                        "SUPER_ADMIN role not found in database. Ensure Flyway V1 migration ran."
                ));

        User superAdmin = new User();
        superAdmin.setFirstName(superAdminProperties.getFirstName().trim());
        superAdmin.setLastName(superAdminProperties.getLastName().trim());
        superAdmin.setEmail(superAdminProperties.getEmail().trim().toLowerCase());
        superAdmin.setPhone(superAdminProperties.getPhone());
        superAdmin.setPasswordHash(passwordEncoder.encode(superAdminProperties.getPassword()));
        superAdmin.setRole(superAdminRole);
        superAdmin.setIsActive(true);
        superAdmin.setTokenVersion(0);

        User saved = userRepository.save(superAdmin);

        auditLogService.logSystem(
                "SUPER_ADMIN_SEEDED",
                "User",
                saved.getId(),
                "{\"email\":\"" + saved.getEmail() + "\"}"
        );

        log.info("Seeded initial SUPER_ADMIN account: {}", saved.getEmail());
    }
}