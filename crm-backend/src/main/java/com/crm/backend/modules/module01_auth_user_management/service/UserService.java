package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.dto.user.ChangePasswordRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.user.CreateUserRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.user.UpdateProfileRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.user.UpdateUserRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.user.UpdateUserStatusRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.user.UserResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.Team;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.mapper.UserMapper;
import com.crm.backend.modules.module01_auth_user_management.repository.RoleRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.TeamRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.security.authorization.HierarchyAccessService;
import com.crm.backend.security.principal.CustomUserDetails;
import com.crm.backend.security.principal.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TeamRepository teamRepository;
    private final PasswordEncoder passwordEncoder;
    private final HierarchyAccessService hierarchyAccessService;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public UserResponse createUser(CreateUserRequest request, CustomUserDetails actor, String ipAddress) {
        hierarchyAccessService.assertCanCreateRole(actor, request.getRole());

        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw CrmException.conflict("A user with email '" + email + "' already exists");
        }

        Role role = roleRepository.findByName(request.getRole())
                .orElseThrow(() -> CrmException.notFound("Role not found: " + request.getRole()));

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User manager = resolveManager(request.getManagerId(), actorUser, request.getRole());
        Team team = resolveTeam(request.getTeamId());

        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(email);
        user.setPhone(trimOrNull(request.getPhone()));
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setManager(manager);
        user.setTeam(team);
        user.setIsActive(true);
        user.setTokenVersion(0);
        user.setCreatedBy(actorUser);

        User saved = userRepository.save(user);

        auditLogService.log(
                actorUser,
                "USER_CREATED",
                "User",
                saved.getId(),
                "{\"email\":\"" + saved.getEmail() + "\",\"role\":\"" + saved.getRoleName() + "\"}",
                ipAddress
        );

        return userMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> listUsers(
            String search,
            RoleName role,
            Boolean activeOnly,
            Long teamId,
            Long managerId,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            throw CrmException.forbidden("Employees cannot list company users");
        }

        RoleName effectiveRole = role;
        Long effectiveManagerId = managerId;

        if (actor.getRoleName() == RoleName.ADMIN && role != null && !actor.getRoleName().outranks(role)) {
            throw CrmException.forbidden("Admins cannot query users of role " + role);
        }

        if (actor.getRoleName() == RoleName.TEAM_LEAD) {
            effectiveRole = RoleName.EMPLOYEE;
            effectiveManagerId = actor.getId();
        }

        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Page<UserResponse> page = userRepository
                .searchUsers(normalizedSearch, effectiveRole, excludeSuperAdmin, activeOnly, teamId, effectiveManagerId, pageable)
                .map(userMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id, CustomUserDetails actor) {
        User target = userRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("User not found with id: " + id));
        hierarchyAccessService.assertCanViewUser(actor, target);
        return userMapper.toResponse(target);
    }

    @Transactional
    public UserResponse updateUser(
            Long id,
            UpdateUserRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        User target = userRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("User not found with id: " + id));
        hierarchyAccessService.assertCanManageUser(actor, target);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        target.setFirstName(request.getFirstName().trim());
        target.setLastName(request.getLastName().trim());
        target.setPhone(trimOrNull(request.getPhone()));

        if (request.getManagerId() != null) {
            User newManager = userRepository.findByIdWithDetails(request.getManagerId())
                    .orElseThrow(() -> CrmException.notFound("Manager not found with id: " + request.getManagerId()));
            hierarchyAccessService.assertValidManager(target.getRoleName(), newManager);
            target.setManager(newManager);
        }

        if (request.getTeamId() != null) {
            target.setTeam(resolveTeam(request.getTeamId()));
        }

        User saved = userRepository.save(target);
        CustomUserDetailsService.invalidate(saved.getEmail());

        auditLogService.log(
                actorUser,
                "USER_UPDATED",
                "User",
                saved.getId(),
                "{\"email\":\"" + saved.getEmail() + "\"}",
                ipAddress
        );

        return userMapper.toResponse(saved);
    }

    @Transactional
    public UserResponse updateUserStatus(
            Long id,
            UpdateUserStatusRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        if (actor.getId().equals(id)) {
            throw CrmException.badRequest("You cannot activate or deactivate your own account");
        }

        User target = userRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("User not found with id: " + id));
        hierarchyAccessService.assertCanManageUser(actor, target);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        boolean activate = Boolean.TRUE.equals(request.getIsActive());
        target.setIsActive(activate);
        if (!activate) {
            // Immediately invalidate all active JWTs for deactivated user
            target.incrementTokenVersion();
        }

        User saved = userRepository.save(target);
        CustomUserDetailsService.invalidate(saved.getEmail());

        auditLogService.log(
                actorUser,
                activate ? "USER_ACTIVATED" : "USER_DEACTIVATED",
                "User",
                saved.getId(),
                "{\"email\":\"" + saved.getEmail() + "\"}",
                ipAddress
        );

        return userMapper.toResponse(saved);
    }

    @Transactional
    public UserResponse updateMyProfile(Long userId, UpdateProfileRequest request, String ipAddress) {
        User user = userRepository.findByIdWithDetails(userId)
                .orElseThrow(() -> CrmException.notFound("User not found"));

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setPhone(trimOrNull(request.getPhone()));

        User saved = userRepository.save(user);
        CustomUserDetailsService.invalidate(saved.getEmail());
        auditLogService.log(user, "PROFILE_UPDATED", "User", saved.getId(), null, ipAddress);

        return userMapper.toResponse(saved);
    }

    @Transactional
    public void changeMyPassword(Long userId, ChangePasswordRequest request, String ipAddress) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw CrmException.badRequest("New password and confirm password do not match");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> CrmException.notFound("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw CrmException.badRequest("Current password is incorrect");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw CrmException.badRequest("New password must be different from your current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);
        CustomUserDetailsService.invalidate(user.getEmail());

        auditLogService.log(user, "PASSWORD_CHANGED", "User", user.getId(), null, ipAddress);
    }

    private User resolveManager(Long managerId, User actorUser, RoleName targetRole) {
        User manager;
        if (managerId != null) {
            manager = userRepository.findByIdWithDetails(managerId)
                    .orElseThrow(() -> CrmException.notFound("Manager not found with id: " + managerId));
        } else {
            manager = actorUser;
        }
        hierarchyAccessService.assertValidManager(targetRole, manager);
        return manager;
    }

    private Team resolveTeam(Long teamId) {
        if (teamId == null) {
            return null;
        }
        return teamRepository.findById(teamId)
                .orElseThrow(() -> CrmException.notFound("Team not found with id: " + teamId));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}