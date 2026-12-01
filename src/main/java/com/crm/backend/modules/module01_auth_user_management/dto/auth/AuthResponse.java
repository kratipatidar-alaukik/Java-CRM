package com.crm.backend.modules.module01_auth_user_management.dto.auth;

import com.crm.backend.modules.module01_auth_user_management.entity.Permission;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class AuthResponse {

    private final String accessToken;
    private final String refreshToken;
    private final String tokenType;
    private final long expiresInMs;
    private final AuthUserInfo user;

    @Getter
    @Builder
    public static class AuthUserInfo {
        private final Long id;
        private final String firstName;
        private final String lastName;
        private final String fullName;
        private final String email;
        private final RoleName role;
        private final int hierarchyLevel;
        private final Long teamId;
        private final String teamName;
        private final List<String> permissions;

        public static AuthUserInfo from(User user) {
            List<String> permissionCodes = user.getRole() != null && user.getRole().getPermissions() != null
                    ? user.getRole().getPermissions().stream()
                            .map(Permission::getCode)
                            .sorted()
                            .toList()
                    : List.of();

            return AuthUserInfo.builder()
                    .id(user.getId())
                    .firstName(user.getFirstName())
                    .lastName(user.getLastName())
                    .fullName(user.getFullName())
                    .email(user.getEmail())
                    .role(user.getRoleName())
                    .hierarchyLevel(user.getHierarchyLevel())
                    .teamId(user.getTeam() != null ? user.getTeam().getId() : null)
                    .teamName(user.getTeam() != null ? user.getTeam().getName() : null)
                    .permissions(permissionCodes)
                    .build();
        }
    }
}