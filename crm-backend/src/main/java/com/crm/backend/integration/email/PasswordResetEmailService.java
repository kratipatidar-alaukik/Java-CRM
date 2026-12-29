package com.crm.backend.integration.email;

public interface PasswordResetEmailService {

    void sendPasswordResetEmail(String toEmail, String fullName, String resetLink, long expiryMinutes);
}