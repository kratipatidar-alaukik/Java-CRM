package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.config.JwtProperties;
import com.crm.backend.config.PasswordResetProperties;
import com.crm.backend.integration.email.PasswordResetEmailService;
import com.crm.backend.modules.module01_auth_user_management.dto.auth.AuthResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.auth.LoginRequest;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.PasswordResetTokenRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private JwtProperties jwtProperties;
    @Mock private PasswordResetProperties passwordResetProperties;
    @Mock private PasswordResetEmailService passwordResetEmailService;
    @Mock private LoginHistoryService loginHistoryService;
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginSuccessReturnsTokensAndRecordsHistory() {
        User user = activeAdmin();
        LoginRequest req = new LoginRequest();
        req.setEmail("admin@crm.com");
        req.setPassword("Secret@123");

        when(userRepository.findByEmailWithAuthDetails("admin@crm.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Secret@123", "encoded")).thenReturn(true);
        when(jwtService.generateAccessToken(any())).thenReturn("access-jwt");
        when(jwtService.generateRefreshToken(any())).thenReturn("refresh-jwt");
        when(jwtProperties.getAccessTokenExpirationMs()).thenReturn(900_000L);

        AuthResponse response = authService.login(req, "127.0.0.1", "JUnit");

        assertEquals("access-jwt", response.getAccessToken());
        assertEquals("refresh-jwt", response.getRefreshToken());
        assertEquals(RoleName.ADMIN, response.getUser().getRole());
        verify(loginHistoryService).recordSuccess(eq(user), eq("127.0.0.1"), eq("JUnit"));
    }

    @Test
    void loginInactiveUserThrowsForbiddenAndRecordsInactiveAttempt() {
        User user = activeAdmin();
        user.setIsActive(false);
        LoginRequest req = new LoginRequest();
        req.setEmail("admin@crm.com");
        req.setPassword("Secret@123");

        when(userRepository.findByEmailWithAuthDetails("admin@crm.com")).thenReturn(Optional.of(user));

        CrmException ex = assertThrows(
                CrmException.class,
                () -> authService.login(req, "127.0.0.1", "JUnit")
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(loginHistoryService).recordInactiveAccount(user, "127.0.0.1", "JUnit");
    }

    @Test
    void logoutIncrementsTokenVersion() {
        User user = activeAdmin();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        authService.logout(1L, "127.0.0.1");

        assertEquals(1, user.getTokenVersion());
        verify(userRepository).save(user);
        verify(auditLogService).log(eq(user), eq("USER_LOGOUT"), eq("User"), eq(1L), eq(null), eq("127.0.0.1"));
    }

    private User activeAdmin() {
        Role role = new Role();
        role.setId(2L);
        role.setName(RoleName.ADMIN);
        role.setHierarchyLevel(2);

        User u = new User();
        u.setId(1L);
        u.setFirstName("Admin");
        u.setLastName("One");
        u.setEmail("admin@crm.com");
        u.setPasswordHash("encoded");
        u.setRole(role);
        u.setIsActive(true);
        u.setTokenVersion(0);
        return u;
    }
}