package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.config.JwtProperties;
import com.crm.backend.config.PasswordResetProperties;
import com.crm.backend.integration.email.PasswordResetEmailService;
import com.crm.backend.modules.module01_auth_user_management.dto.auth.AuthResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.auth.ForgotPasswordRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.auth.LoginRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.auth.RefreshTokenRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.auth.ResetPasswordRequest;
import com.crm.backend.modules.module01_auth_user_management.entity.PasswordResetToken;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.PasswordResetTokenRepository;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.security.jwt.JwtService;
import com.crm.backend.security.principal.CustomUserDetails;
import com.crm.backend.security.principal.CustomUserDetailsService;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final PasswordResetProperties passwordResetProperties;
    private final PasswordResetEmailService passwordResetEmailService;
    private final LoginHistoryService loginHistoryService;
    private final AuditLogService auditLogService;

    @Transactional
    public AuthResponse login(LoginRequest request, String ipAddress, String userAgent) {
        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmailWithAuthDetails(email).orElse(null);
        if (user == null) {
            loginHistoryService.recordFailed(email, "Account not found", ipAddress, userAgent);
            throw CrmException.unauthorized("Invalid email or password");
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            loginHistoryService.recordInactiveAccount(user, ipAddress, userAgent);
            throw CrmException.forbidden("Your account is deactivated. Please contact your administrator.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            loginHistoryService.recordFailed(email, "Invalid password", ipAddress, userAgent);
            throw CrmException.unauthorized("Invalid email or password");
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        loginHistoryService.recordSuccess(user, ipAddress, userAgent);

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken().trim();
        String email;
        try {
            email = jwtService.extractEmail(refreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            throw CrmException.unauthorized("Invalid or expired refresh token");
        }

        User user = userRepository.findByEmailWithAuthDetails(email)
                .orElseThrow(() -> CrmException.unauthorized("Invalid or expired refresh token"));

        CustomUserDetails userDetails = CustomUserDetails.from(user);
        if (!jwtService.isRefreshTokenValid(refreshToken, userDetails)) {
            throw CrmException.unauthorized("Invalid or expired refresh token");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public void logout(Long userId, String ipAddress) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> CrmException.notFound("User not found"));

        user.incrementTokenVersion();
        userRepository.save(user);
        CustomUserDetailsService.invalidate(user.getEmail());

        auditLogService.log(user, "USER_LOGOUT", "User", user.getId(), null, ipAddress);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request, String ipAddress) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);

        // Return silently if user does not exist or is inactive (prevents email enumeration)
        if (user == null || !Boolean.TRUE.equals(user.getIsActive())) {
            log.info("Skipping password reset email: no active user found for email={}", email);
            return;
        }

        Instant now = Instant.now();
        passwordResetTokenRepository.invalidateAllActiveTokensForUser(user.getId(), now);

        String rawToken = generateSecureToken();
        String tokenHash = sha256Hex(rawToken);
        Instant expiresAt = now.plus(passwordResetProperties.getTokenExpirationMinutes(), ChronoUnit.MINUTES);

        PasswordResetToken resetToken = PasswordResetToken.create(user, tokenHash, expiresAt);
        passwordResetTokenRepository.save(resetToken);

        String resetLink = passwordResetProperties.getFrontendResetUrl() + "?token=" + rawToken;
        String targetEmail = user.getEmail();
        String targetName = user.getFullName();
        long expiryMinutes = passwordResetProperties.getTokenExpirationMinutes();

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    passwordResetEmailService.sendPasswordResetEmail(
                            targetEmail, targetName, resetLink, expiryMinutes
                    );
                }
            });
        } else {
            passwordResetEmailService.sendPasswordResetEmail(
                    targetEmail, targetName, resetLink, expiryMinutes
            );
        }

        auditLogService.log(user, "PASSWORD_RESET_REQUESTED", "User", user.getId(), null, ipAddress);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request, String ipAddress) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw CrmException.badRequest("New password and confirm password do not match");
        }

        String tokenHash = sha256Hex(request.getToken().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHashWithUser(tokenHash)
                .orElseThrow(() -> CrmException.badRequest("Invalid or expired password reset token"));

        if (!resetToken.isValid()) {
            throw CrmException.badRequest("Invalid or expired password reset token");
        }

        User user = resetToken.getUser();
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw CrmException.forbidden("Account is deactivated");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);
        CustomUserDetailsService.invalidate(user.getEmail());

        resetToken.markUsed();
        passwordResetTokenRepository.save(resetToken);

        auditLogService.log(user, "PASSWORD_RESET_COMPLETED", "User", user.getId(), null, ipAddress);
    }

    @Transactional(readOnly = true)
    public AuthResponse.AuthUserInfo getCurrentUser(Long userId) {
        User user = userRepository.findByIdWithDetails(userId)
                .orElseThrow(() -> CrmException.notFound("User not found"));
        // Ensure permissions are loaded via email fetch or initialize role permissions
        User fullUser = userRepository.findByEmailWithAuthDetails(user.getEmail())
                .orElseThrow(() -> CrmException.notFound("User not found"));
        return AuthResponse.AuthUserInfo.from(fullUser);
    }

    private AuthResponse buildAuthResponse(User user) {
        CustomUserDetails userDetails = CustomUserDetails.from(user);
        String accessToken = jwtService.generateAccessToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresInMs(jwtProperties.getAccessTokenExpirationMs())
                .user(AuthResponse.AuthUserInfo.from(user))
                .build();
    }

    private static final String TOKEN_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private String generateSecureToken() {
        StringBuilder sb = new StringBuilder(24);
        for (int i = 0; i < 24; i++) {
            sb.append(TOKEN_ALPHABET.charAt(SECURE_RANDOM.nextInt(TOKEN_ALPHABET.length())));
        }
        return sb.toString();
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm not available", ex);
        }
    }
}