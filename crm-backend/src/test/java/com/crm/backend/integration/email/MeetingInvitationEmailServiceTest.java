package com.crm.backend.integration.email;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import jakarta.mail.Message;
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

import java.time.Instant;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeetingInvitationEmailServiceTest {

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Mock
    private JavaMailSender javaMailSender;

    private MeetingInvitationEmailService service;

    @BeforeEach
    void setUp() {
        CommunicationProperties properties = new CommunicationProperties();
        properties.setMode("LIVE");
        properties.getEmail().setEnabled(true);
        properties.getEmail().setFromName("Enterprise CRM");

        service = new MeetingInvitationEmailService(mailSenderProvider, properties);
        ReflectionTestUtils.setField(service, "smtpHost", "smtp.gmail.com");
        ReflectionTestUtils.setField(service, "smtpUsername", "museumticket9@gmail.com");
        ReflectionTestUtils.setField(service, "smtpPassword", "app-password");
    }

    @Test
    void dispatchesMeetingInviteToSpecificRecipient() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        MeetingInvitationEvent event = new MeetingInvitationEvent(
                10L,
                "Scheduled",
                "Q4 Product Demo",
                "VIDEO_CALL",
                "SCHEDULED",
                Instant.parse("2026-12-30T10:00:00Z"),
                Instant.parse("2026-12-30T10:30:00Z"),
                null,
                "https://meet.google.com/demo",
                "Demo agenda",
                null,
                "Super Admin",
                "admin@crm.com",
                List.of(new MeetingInvitationEvent.InviteRecipient("guest@example.com", "Guest User"))
        );

        service.dispatchInvites(event);

        verify(javaMailSender).send(mimeMessage);
        assertEquals("Enterprise CRM - Meeting Scheduled: Q4 Product Demo", mimeMessage.getSubject());
        assertEquals("guest@example.com", mimeMessage.getRecipients(Message.RecipientType.TO)[0].toString());
    }
}
