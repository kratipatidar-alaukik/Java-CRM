package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SmtpEmailGatewayTest {

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Mock
    private JavaMailSender javaMailSender;

    @Mock
    private CallMeBotWhatsAppGateway callMeBotWhatsAppGateway;

    @Mock
    private TwilioWhatsAppGateway twilioWhatsAppGateway;

    @Mock
    private WhatsAppCloudGateway whatsAppCloudGateway;

    private CommunicationProperties properties;
    private SmtpEmailGateway smtpEmailGateway;
    private MockCommunicationGateway mockCommunicationGateway;
    private RoutingCommunicationGateway routingGateway;

    @BeforeEach
    void setUp() {
        properties = new CommunicationProperties();
        properties.setMode("LIVE");
        properties.getEmail().setEnabled(true);
        properties.getEmail().setFromName("Enterprise CRM");
        properties.getEmail().setFromAddress("crm-noreply@example.com");

        smtpEmailGateway = new SmtpEmailGateway(mailSenderProvider, properties);
        ReflectionTestUtils.setField(smtpEmailGateway, "smtpHost", "smtp.gmail.com");
        ReflectionTestUtils.setField(smtpEmailGateway, "smtpUsername", "crm-noreply@example.com");
        ReflectionTestUtils.setField(smtpEmailGateway, "smtpPassword", "app-password-secret");

        mockCommunicationGateway = new MockCommunicationGateway(properties);
        routingGateway = new RoutingCommunicationGateway(
                properties,
                callMeBotWhatsAppGateway,
                twilioWhatsAppGateway,
                whatsAppCloudGateway,
                smtpEmailGateway,
                mockCommunicationGateway
        );
    }

    @Test
    void sendsEmailViaSmtpWhenConfigured() throws Exception {
        MimeMessage realMimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(javaMailSender.createMimeMessage()).thenReturn(realMimeMessage);

        CommunicationMessage msg = emailMessage("client@company.com", "Quotation Follow-Up", "Hello from CRM");

        GatewayDispatchResult result = routingGateway.send(msg);

        assertTrue(result.isSuccess());
        assertEquals(DeliveryStatus.SENT, result.getStatus());
        assertNotNull(result.getProviderMessageId());
        assertEquals("LIVE_SMTP_EMAIL", routingGateway.modeName());
        assertEquals("Quotation Follow-Up", realMimeMessage.getSubject());
        verify(javaMailSender).send(realMimeMessage);
    }

    @Test
    void fallsBackToMockWhenSmtpCredentialsMissing() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(null);
        ReflectionTestUtils.setField(smtpEmailGateway, "smtpPassword", "YOUR_GMAIL_APP_PASSWORD");

        CommunicationMessage msg = emailMessage("client@company.com", "Test", "Hello");

        GatewayDispatchResult result = routingGateway.send(msg);

        assertTrue(result.isSuccess());
        assertTrue(result.getProviderMessageId().startsWith("MOCK-EMAIL-"));
        assertEquals("LIVE", routingGateway.modeName());
        assertFalse(smtpEmailGateway.isReady());
    }

    @Test
    void returnsFailedResultWhenSmtpSendThrows() {
        MimeMessage realMimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(javaMailSender.createMimeMessage()).thenReturn(realMimeMessage);
        doThrow(new MailSendException("535 Authentication failed")).when(javaMailSender).send(any(MimeMessage.class));

        CommunicationMessage msg = emailMessage("client@company.com", "Test", "Hello");

        GatewayDispatchResult result = smtpEmailGateway.send(msg);

        assertFalse(result.isSuccess());
        assertEquals(DeliveryStatus.FAILED, result.getStatus());
        assertTrue(result.getErrorMessage().contains("535 Authentication failed"));
    }

    private CommunicationMessage emailMessage(String recipient, String subject, String body) {
        CommunicationMessage msg = new CommunicationMessage();
        msg.setChannel(CommunicationChannel.EMAIL);
        msg.setRecipientAddress(recipient);
        msg.setSubject(subject);
        msg.setBody(body);
        return msg;
    }

    @Test
    void combinesModeNamesWhenWhatsAppAndSmtpBothLive() {
        properties.getTwilio().setEnabled(true);
        properties.getTwilio().setAccountSid("AC123456");
        properties.getTwilio().setAuthToken("token-123");
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(twilioWhatsAppGateway.modeName()).thenReturn("LIVE_TWILIO_WHATSAPP");

        assertEquals("LIVE_TWILIO_WHATSAPP + LIVE_SMTP_EMAIL", routingGateway.modeName());
    }

    @Test
    void resolvesConfiguredSenderAndSendsPdfAttachmentViaSmtp() throws Exception {
        MimeMessage realMimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(javaMailSender.createMimeMessage()).thenReturn(realMimeMessage);

        assertEquals("crm-noreply@example.com",
                routingGateway.resolveSenderAddress(CommunicationChannel.EMAIL, "user@crm.local"));

        CommunicationMessage msg = emailMessage("buyer@acme.com", "Quotation QT-101", "Please see attached PDF.");
        GatewayDispatchResult result = routingGateway.sendWithAttachment(
                msg, "QT-101.pdf", "%PDF-1.4 sample".getBytes(), "application/pdf"
        );

        assertTrue(result.isSuccess());
        assertEquals(DeliveryStatus.SENT, result.getStatus());
        verify(javaMailSender).send(realMimeMessage);
    }
}
