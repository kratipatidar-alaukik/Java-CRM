package com.crm.backend.integration.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DevPasswordResetEmailService implements PasswordResetEmailService {

    @Override
    public void sendPasswordResetEmail(String toEmail, String fullName, String resetLink, long expiryMinutes) {
        log.info("""
                
                ================ [DEV PASSWORD RESET EMAIL] ================
                To      : {} ({})
                Expires : {} minutes
                Link    : {}
                ============================================================
                """, fullName, toEmail, expiryMinutes, resetLink);
    }
}