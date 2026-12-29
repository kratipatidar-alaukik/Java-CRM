package com.crm.backend.security.principal;

import com.crm.backend.modules.module01_auth_user_management.entity.Permission;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Getter
public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final String email;
    private final String fullName;
    private final String password;
    private final RoleName roleName;
    private final int hierarchyLevel;
    private final int tokenVersion;
    private final boolean active;
    private final Long teamId;
    private final Long managerId;
    private final Collection<? extends GrantedAuthority> authorities;

    private CustomUserDetails(
            Long id,
            String email,
            String fullName,
            String password,
            RoleName roleName,
            int hierarchyLevel,
            int tokenVersion,
            boolean active,
            Long teamId,
            Long managerId,
            Collection<? extends GrantedAuthority> authorities
    ) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.password = password;
        this.roleName = roleName;
        this.hierarchyLevel = hierarchyLevel;
        this.tokenVersion = tokenVersion;
        this.active = active;
        this.teamId = teamId;
        this.managerId = managerId;
        this.authorities = authorities;
    }

    public static CustomUserDetails from(User user) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRoleName().name()));

        if (user.getRole() != null && user.getRole().getPermissions() != null) {
            for (Permission permission : user.getRole().getPermissions()) {
                authorities.add(new SimpleGrantedAuthority(permission.getCode()));
            }
        }

        return new CustomUserDetails(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPasswordHash(),
                user.getRoleName(),
                user.getHierarchyLevel(),
                user.getTokenVersion(),
                Boolean.TRUE.equals(user.getIsActive()),
                user.getTeam() != null ? user.getTeam().getId() : null,
                user.getManager() != null ? user.getManager().getId() : null,
                Collections.unmodifiableList(authorities)
        );
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}