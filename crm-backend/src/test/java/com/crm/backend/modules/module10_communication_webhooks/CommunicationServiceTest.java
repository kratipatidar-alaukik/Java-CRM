package com.crm.backend.modules.module10_communication_webhooks;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module06_deal_pipeline.repository.DealRepository;
import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.dto.AssignConversationRequest;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.SendCommunicationRequest;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationWebhookLog;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import com.crm.backend.modules.module10_communication_webhooks.entity.MessageDirection;
import com.crm.backend.modules.module10_communication_webhooks.entity.WebhookProcessingStatus;
import com.crm.backend.modules.module10_communication_webhooks.gateway.MockCommunicationGateway;
import com.crm.backend.modules.module10_communication_webhooks.mapper.CommunicationMapper;
import com.crm.backend.modules.module10_communication_webhooks.repository.CommunicationMessageRepository;
import com.crm.backend.modules.module10_communication_webhooks.repository.CommunicationWebhookLogRepository;
import com.crm.backend.modules.module10_communication_webhooks.security.WebhookSignatureVerifier;
import com.crm.backend.modules.module10_communication_webhooks.service.CommunicationService;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.service.NotificationService;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommunicationServiceTest {

    @Mock
    private CommunicationMessageRepository messageRepository;
    @Mock
    private CommunicationWebhookLogRepository webhookLogRepository;
    @Mock
    private ContactRepository contactRepository;
    @Mock
    private LeadRepository leadRepository;
    @Mock
    private DealRepository dealRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;

    private CommunicationProperties properties;
    private WebhookSignatureVerifier signatureVerifier;
    private CommunicationService communicationService;

    private User adminUser;
    private User repUser;
    private CustomUserDetails adminPrincipal;

    @BeforeEach
    void setUp() {
        properties = new CommunicationProperties();
        properties.setMode("MOCK");
        properties.setWebhookSecret("test-webhook-secret-key");
        properties.setDefaultSenderEmail("crm@enterprise.local");
        properties.setDefaultSenderPhone("+15550100999");

        signatureVerifier = new WebhookSignatureVerifier(properties);
        communicationService = new CommunicationService(
                messageRepository,
                webhookLogRepository,
                contactRepository,
                leadRepository,
                dealRepository,
                userRepository,
                new MockCommunicationGateway(properties),
                signatureVerifier,
                properties,
                new CommunicationMapper(),
                notificationService,
                auditLogService,
                new ObjectMapper()
        );

        Role adminRole = new Role();
        adminRole.setName(RoleName.ADMIN);
        adminRole.setHierarchyLevel(3);

        adminUser = new User();
        adminUser.setId(10L);
        adminUser.setFirstName("Riya");
        adminUser.setLastName("Kapoor");
        adminUser.setEmail("riya@crm.com");
        adminUser.setPasswordHash("hashed");
        adminUser.setRole(adminRole);
        adminUser.setIsActive(true);
        adminUser.setTokenVersion(0);
        adminPrincipal = CustomUserDetails.from(adminUser);

        Role repRole = new Role();
        repRole.setName(RoleName.EMPLOYEE);
        repRole.setHierarchyLevel(1);

        repUser = new User();
        repUser.setId(25L);
        repUser.setFirstName("Arjun");
        repUser.setLastName("Mehta");
        repUser.setEmail("arjun@crm.com");
        repUser.setPasswordHash("hashed");
        repUser.setRole(repRole);
        repUser.setIsActive(true);
        repUser.setTokenVersion(0);
    }

    @Test
    void sendMessage_dispatchesViaGatewayAndRecordsAudit() {
        SendCommunicationRequest request = new SendCommunicationRequest();
        request.setChannel(CommunicationChannel.WHATSAPP);
        request.setRecipientAddress("+919876543210");
        request.setBody("Sharing the updated enterprise quotation.");

        when(userRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(adminUser));
        when(messageRepository.save(any(CommunicationMessage.class))).thenAnswer(inv -> {
            CommunicationMessage m = inv.getArgument(0);
            if (m.getId() == null) {
                m.setId(101L);
            }
            return m;
        });

        CommunicationMessageResponse response = communicationService.sendMessage(request, adminPrincipal, "127.0.0.1");

        assertEquals(101L, response.getId());
        assertEquals(CommunicationChannel.WHATSAPP, response.getChannel());
        assertEquals(MessageDirection.OUTBOUND, response.getDirection());
        assertEquals(DeliveryStatus.SENT, response.getStatus());
        assertNotNull(response.getProviderMessageId());
        assertTrue(response.getProviderMessageId().startsWith("MOCK-WA-"));
        verify(auditLogService).log(eq(adminUser), eq("COMMUNICATION_SENT"), eq("CommunicationMessage"), eq(101L), any(), eq("127.0.0.1"));
    }

    @Test
    void processInboundWebhook_rejectsInvalidSignatureAndLogsAudit() {
        String rawJson = """
                {"externalEventId":"evt-bad-1","channel":"WHATSAPP","senderAddress":"+919876543210","body":"Hello"}
                """;

        CrmException ex = assertThrows(
                CrmException.class,
                () -> communicationService.processInboundWebhook(rawJson, "sha256=deadbeef")
        );

        assertEquals(401, ex.getStatus().value());
        ArgumentCaptor<CommunicationWebhookLog> logCaptor = ArgumentCaptor.forClass(CommunicationWebhookLog.class);
        verify(webhookLogRepository).save(logCaptor.capture());
        assertFalse(logCaptor.getValue().getSignatureValid());
        assertEquals(WebhookProcessingStatus.REJECTED_SIGNATURE, logCaptor.getValue().getProcessingStatus());
        verify(messageRepository, never()).save(any());
    }

    @Test
    void processInboundWebhook_acceptsValidSignatureMatchesContactAndNotifiesOwner() {
        Contact contact = new Contact();
        contact.setId(55L);
        contact.setFirstName("Neha");
        contact.setLastName("Verma");
        contact.setEmail("neha@acme.com");
        contact.setPhone("+919876543210");
        contact.setOwner(repUser);

        String rawJson = """
                {"externalEventId":"evt-ok-1","channel":"EMAIL","senderAddress":"neha@acme.com","subject":"Re: Proposal","body":"Looks great, let's proceed."}
                """;
        String validSig = "sha256=" + signatureVerifier.computeHexSignature(rawJson);

        when(webhookLogRepository.existsByExternalEventId("evt-ok-1")).thenReturn(false);
        when(contactRepository.findByEmailIgnoreCase("neha@acme.com")).thenReturn(Optional.of(contact));
        when(messageRepository.save(any(CommunicationMessage.class))).thenAnswer(inv -> {
            CommunicationMessage m = inv.getArgument(0);
            m.setId(202L);
            return m;
        });

        CommunicationMessageResponse response = communicationService.processInboundWebhook(rawJson, validSig);

        assertEquals(202L, response.getId());
        assertEquals(MessageDirection.INBOUND, response.getDirection());
        assertEquals(DeliveryStatus.RECEIVED, response.getStatus());
        assertEquals(55L, response.getContactId());
        assertEquals(25L, response.getAssignedToId());
        assertTrue(Boolean.TRUE.equals(response.getWebhookSignatureValid()));

        verify(notificationService).createNotification(
                eq(25L),
                any(),
                any(),
                eq(NotificationType.COMMUNICATION_RECEIVED),
                eq("CommunicationMessage"),
                eq(202L)
        );
    }

    @Test
    void processInboundWebhook_ignoresDuplicateExternalEventIdIdempotently() {
        CommunicationMessage existing = new CommunicationMessage();
        existing.setId(303L);
        existing.setChannel(CommunicationChannel.SMS);
        existing.setDirection(MessageDirection.INBOUND);
        existing.setStatus(DeliveryStatus.RECEIVED);
        existing.setRecipientAddress("+15550100999");
        existing.setSenderAddress("+919999988888");
        existing.setBody("Duplicate reply");
        existing.setIdempotencyKey("evt-dup-1");

        String rawJson = """
                {"externalEventId":"evt-dup-1","channel":"SMS","senderAddress":"+919999988888","body":"Duplicate reply"}
                """;
        String validSig = signatureVerifier.computeHexSignature(rawJson);

        when(webhookLogRepository.existsByExternalEventId("evt-dup-1")).thenReturn(true);
        when(messageRepository.findByIdempotencyKey("evt-dup-1")).thenReturn(Optional.of(existing));

        CommunicationMessageResponse response = communicationService.processInboundWebhook(rawJson, validSig);

        assertEquals(303L, response.getId());
        verify(messageRepository, never()).save(any());
        verify(notificationService, never()).createNotification(any(), any(), any(), any(), any(), any());
    }

    @Test
    void processDeliveryReceipt_updatesStatusToRead() {
        CommunicationMessage outbound = new CommunicationMessage();
        outbound.setId(404L);
        outbound.setChannel(CommunicationChannel.WHATSAPP);
        outbound.setDirection(MessageDirection.OUTBOUND);
        outbound.setStatus(DeliveryStatus.SENT);
        outbound.setRecipientAddress("+919876543210");
        outbound.setBody("Demo check-in");
        outbound.setProviderMessageId("mock-wh-abc123");

        String rawJson = """
                {"externalEventId":"rcpt-1","providerMessageId":"mock-wh-abc123","status":"READ"}
                """;
        String validSig = "sha256=" + signatureVerifier.computeHexSignature(rawJson);

        when(webhookLogRepository.existsByExternalEventId("rcpt-1")).thenReturn(false);
        when(messageRepository.findByProviderMessageId("mock-wh-abc123")).thenReturn(Optional.of(outbound));
        when(messageRepository.save(any(CommunicationMessage.class))).thenAnswer(inv -> inv.getArgument(0));

        CommunicationMessageResponse response = communicationService.processDeliveryReceipt(rawJson, validSig);

        assertEquals(DeliveryStatus.READ, response.getStatus());
        assertNotNull(response.getDeliveredAt());
        assertNotNull(response.getReadAt());
    }

    @Test
    void assignConversation_updatesAssigneeAndNotifiesUser() {
        CommunicationMessage thread = new CommunicationMessage();
        thread.setId(505L);
        thread.setChannel(CommunicationChannel.WHATSAPP);
        thread.setDirection(MessageDirection.INBOUND);
        thread.setStatus(DeliveryStatus.RECEIVED);
        thread.setRecipientAddress("+15550100999");
        thread.setSenderAddress("+919876543210");
        thread.setBody("Need help with onboarding");

        AssignConversationRequest req = new AssignConversationRequest();
        req.setAssignedToId(25L);

        when(messageRepository.findByIdWithDetails(505L)).thenReturn(Optional.of(thread));
        when(userRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(adminUser));
        when(userRepository.findByIdWithDetails(25L)).thenReturn(Optional.of(repUser));
        when(messageRepository.save(any(CommunicationMessage.class))).thenAnswer(inv -> inv.getArgument(0));

        CommunicationMessageResponse response = communicationService.assignConversation(505L, req, adminPrincipal, "127.0.0.1");

        assertEquals(25L, response.getAssignedToId());
        assertEquals("Arjun Mehta", response.getAssignedToName());
        verify(notificationService).createNotification(
                eq(25L),
                eq("Conversation assigned to you"),
                any(),
                eq(NotificationType.COMMUNICATION_RECEIVED),
                eq("CommunicationMessage"),
                eq(505L)
        );
    }

    @Test
    void verifyWhatsAppChallenge_validatesVerifyToken() {
        properties.getWhatsapp().setVerifyToken("crm-wa-verify-secret");
        assertEquals("99887766", communicationService.verifyWhatsAppChallenge("subscribe", "crm-wa-verify-secret", "99887766"));

        CrmException ex = assertThrows(
                CrmException.class,
                () -> communicationService.verifyWhatsAppChallenge("subscribe", "wrong-token", "99887766")
        );
        assertEquals(403, ex.getStatus().value());
    }

    @Test
    void processMetaWhatsAppWebhook_parsesInboundAndStatusReceiptWithMetaSignature() {
        properties.getWhatsapp().setAppSecret("meta-app-secret-123");

        Contact contact = new Contact();
        contact.setId(55L);
        contact.setFirstName("Neha");
        contact.setLastName("Verma");
        contact.setPhone("+919876543210");
        contact.setOwner(repUser);

        CommunicationMessage outbound = new CommunicationMessage();
        outbound.setId(606L);
        outbound.setChannel(CommunicationChannel.WHATSAPP);
        outbound.setDirection(MessageDirection.OUTBOUND);
        outbound.setStatus(DeliveryStatus.SENT);
        outbound.setRecipientAddress("+919876543210");
        outbound.setBody("Welcome to Enterprise CRM");
        outbound.setProviderMessageId("wamid.OUT123");

        String metaPayload = """
                {
                  "object": "whatsapp_business_account",
                  "entry": [{
                    "changes": [{
                      "value": {
                        "metadata": { "display_phone_number": "15550100999" },
                        "messages": [{
                          "from": "919876543210",
                          "id": "wamid.IN999",
                          "type": "text",
                          "text": { "body": "Please call me tomorrow." }
                        }],
                        "statuses": [{
                          "id": "wamid.OUT123",
                          "status": "read"
                        }]
                      }
                    }]
                  }]
                }
                """;
        String metaSig = "sha256=" + signatureVerifier.computeHexSignature(metaPayload, "meta-app-secret-123");

        when(webhookLogRepository.existsByExternalEventId("meta-msg-wamid.IN999")).thenReturn(false);
        when(webhookLogRepository.existsByExternalEventId("meta-st-wamid.OUT123-READ")).thenReturn(false);
        when(contactRepository.findFirstByPhone("919876543210")).thenReturn(Optional.empty());
        when(contactRepository.findFirstByPhone("+919876543210")).thenReturn(Optional.of(contact));
        when(messageRepository.findByProviderMessageId("wamid.OUT123")).thenReturn(Optional.of(outbound));
        when(messageRepository.save(any(CommunicationMessage.class))).thenAnswer(inv -> {
            CommunicationMessage m = inv.getArgument(0);
            if (m.getId() == null) {
                m.setId(707L);
            }
            return m;
        });

        int processed = communicationService.processMetaWhatsAppWebhook(metaPayload, metaSig);

        assertEquals(2, processed);
        assertEquals(DeliveryStatus.READ, outbound.getStatus());
        assertNotNull(outbound.getReadAt());
        verify(notificationService).createNotification(
                eq(25L),
                any(),
                any(),
                eq(NotificationType.COMMUNICATION_RECEIVED),
                eq("CommunicationMessage"),
                eq(707L)
        );
    }

    @Test
    void whatsappLiveReady_rejectsPlaceholderCredentials() {
        properties.setMode("LIVE");
        properties.getWhatsapp().setEnabled(true);
        properties.getWhatsapp().setPhoneNumberId("YOUR_META_PHONE_NUMBER_ID");
        properties.getWhatsapp().setAccessToken("YOUR_META_ACCESS_TOKEN");
        assertFalse(properties.isWhatsAppLiveReady());

        properties.getWhatsapp().setPhoneNumberId("123456789012345");
        properties.getWhatsapp().setAccessToken("EAAG_REAL_TOKEN");
        assertTrue(properties.isWhatsAppLiveReady());
    }

    @Test
    void twilioLiveReady_rejectsPlaceholderCredentials() {
        properties.setMode("LIVE");
        properties.getTwilio().setEnabled(true);
        properties.getTwilio().setAccountSid("YOUR_TWILIO_ACCOUNT_SID");
        properties.getTwilio().setAuthToken("YOUR_TWILIO_AUTH_TOKEN");
        assertFalse(properties.isTwilioWhatsAppLiveReady());

        properties.getTwilio().setAccountSid("AC1234567890abcdef");
        properties.getTwilio().setAuthToken("real-twilio-token");
        assertTrue(properties.isTwilioWhatsAppLiveReady());
    }

    @Test
    void processTwilioWebhook_handlesInboundReplyAndDeliveryStatus() {
        Contact contact = new Contact();
        contact.setId(77L);
        contact.setFirstName("Aman");
        contact.setLastName("Gupta");
        contact.setPhone("+918269990956");
        contact.setOwner(repUser);

        when(webhookLogRepository.existsByExternalEventId("twilio-in-SM123")).thenReturn(false);
        when(contactRepository.findFirstByPhone("+918269990956")).thenReturn(Optional.of(contact));
        when(messageRepository.save(any(CommunicationMessage.class))).thenAnswer(inv -> {
            CommunicationMessage m = inv.getArgument(0);
            if (m.getId() == null) {
                m.setId(808L);
            }
            return m;
        });

        communicationService.processTwilioWebhook(Map.of(
                "MessageSid", "SM123",
                "From", "whatsapp:+918269990956",
                "To", "whatsapp:+14155238886",
                "Body", "Received via Twilio sandbox!"
        ));

        verify(notificationService).createNotification(
                eq(25L),
                any(),
                any(),
                eq(NotificationType.COMMUNICATION_RECEIVED),
                eq("CommunicationMessage"),
                eq(808L)
        );

        CommunicationMessage outbound = new CommunicationMessage();
        outbound.setId(909L);
        outbound.setChannel(CommunicationChannel.WHATSAPP);
        outbound.setDirection(MessageDirection.OUTBOUND);
        outbound.setStatus(DeliveryStatus.SENT);
        outbound.setRecipientAddress("+918269990956");
        outbound.setBody("Outbound via Twilio");
        outbound.setProviderMessageId("SM_OUT_1");

        when(webhookLogRepository.existsByExternalEventId("twilio-st-SM_OUT_1-DELIVERED")).thenReturn(false);
        when(messageRepository.findByProviderMessageId("SM_OUT_1")).thenReturn(Optional.of(outbound));

        communicationService.processTwilioWebhook(Map.of(
                "MessageSid", "SM_OUT_1",
                "MessageStatus", "delivered"
        ));

        assertEquals(DeliveryStatus.DELIVERED, outbound.getStatus());
        assertNotNull(outbound.getDeliveredAt());
    }

    @Test
    void callMeBotLiveReady_rejectsPlaceholderCredentials() {
        properties.setMode("LIVE");
        properties.getCallmebot().setEnabled(true);
        properties.getCallmebot().setApiKey("YOUR_CALLMEBOT_API_KEY");
        assertFalse(properties.isCallMeBotLiveReady());

        properties.getCallmebot().setApiKey("1234567");
        assertTrue(properties.isCallMeBotLiveReady());
    }
}
