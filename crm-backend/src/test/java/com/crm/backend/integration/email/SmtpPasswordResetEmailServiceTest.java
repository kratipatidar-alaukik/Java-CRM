package com.crm.backend.integration.email;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SmtpPasswordResetEmailServiceTest {

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Mock
    private JavaMailSender javaMailSender;

    @Mock
    private DevPasswordResetEmailService devFallback;

    private CommunicationProperties properties;
    private SmtpPasswordResetEmailService service;

    @BeforeEach
    void setUp() {
        properties = new CommunicationProperties();
        properties.setMode("LIVE");
        properties.getEmail().setEnabled(true);
        properties.getEmail().setFromName("Enterprise CRM");

        service = new SmtpPasswordResetEmailService(mailSenderProvider, properties, devFallback);
        ReflectionTestUtils.setField(service, "smtpHost", "smtp.gmail.com");
        ReflectionTestUtils.setField(service, "smtpUsername", "noreply@crm.test");
        ReflectionTestUtils.setField(service, "smtpPassword", "real-app-password");
    }

    @Test
    void sendsLiveResetEmailWhenSmtpConfigured() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        service.sendPasswordResetEmail("user@company.com", "Khushi Singh", "http://localhost:4200/reset-password?token=abc", 30);

        verify(javaMailSender).send(mimeMessage);
        verifyNoInteractions(devFallback);
        assertEquals("Enterprise CRM - Password Reset Request", mimeMessage.getSubject());
        jakarta.mail.Multipart multipart = (jakarta.mail.Multipart) mimeMessage.getContent();
        String plain = String.valueOf(multipart.getBodyPart(0).getContent());
        assertTrue(plain.contains("abc"));
        assertFalse(plain.contains("localhost"));
    }

    @Test
    void delegatesToDevFallbackWhenSmtpDisabled() {
        properties.getEmail().setEnabled(false);

        service.sendPasswordResetEmail("user@company.com", "Khushi Singh", "http://localhost:4200/reset-password?token=abc", 30);

        verify(devFallback).sendPasswordResetEmail("user@company.com", "Khushi Singh", "http://localhost:4200/reset-password?token=abc", 30);
        verifyNoInteractions(javaMailSender);
    }
}
