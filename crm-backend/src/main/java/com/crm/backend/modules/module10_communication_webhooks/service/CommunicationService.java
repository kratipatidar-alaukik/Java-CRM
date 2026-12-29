package com.crm.backend.modules.module10_communication_webhooks.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import com.crm.backend.modules.module06_deal_pipeline.repository.DealRepository;
import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.dto.AssignConversationRequest;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationSummaryResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.DeliveryReceiptWebhookRequest;
import com.crm.backend.modules.module10_communication_webhooks.dto.InboundWebhookPayload;
import com.crm.backend.modules.module10_communication_webhooks.dto.SendCommunicationRequest;
import com.crm.backend.modules.module10_communication_webhooks.dto.WebhookLogResponse;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationWebhookLog;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import com.crm.backend.modules.module10_communication_webhooks.entity.MessageDirection;
import com.crm.backend.modules.module10_communication_webhooks.entity.WebhookProcessingStatus;
import com.crm.backend.modules.module10_communication_webhooks.gateway.CommunicationGateway;
import com.crm.backend.modules.module10_communication_webhooks.gateway.GatewayDispatchResult;
import com.crm.backend.modules.module10_communication_webhooks.mapper.CommunicationMapper;
import com.crm.backend.modules.module10_communication_webhooks.repository.CommunicationMessageRepository;
import com.crm.backend.modules.module10_communication_webhooks.repository.CommunicationWebhookLogRepository;
import com.crm.backend.modules.module10_communication_webhooks.security.WebhookSignatureVerifier;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.service.NotificationService;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommunicationService {

    private final CommunicationMessageRepository messageRepository;
    private final CommunicationWebhookLogRepository webhookLogRepository;
    private final ContactRepository contactRepository;
    private final LeadRepository leadRepository;
    private final DealRepository dealRepository;
    private final UserRepository userRepository;
    private final CommunicationGateway communicationGateway;
    private final WebhookSignatureVerifier signatureVerifier;
    private final CommunicationProperties properties;
    private final CommunicationMapper mapper;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Transactional
    public CommunicationMessageResponse sendMessage(
            SendCommunicationRequest request,
            CustomUserDetails currentUser,
            String ipAddress
    ) {
        User sender = userRepository.findByIdWithDetails(currentUser.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        Contact contact = request.getContactId() != null
                ? contactRepository.findByIdWithDetails(request.getContactId())
                        .orElseThrow(() -> CrmException.notFound("Contact not found: " + request.getContactId()))
                : null;
        Lead lead = request.getLeadId() != null
                ? leadRepository.findByIdWithDetails(request.getLeadId())
                        .orElseThrow(() -> CrmException.notFound("Lead not found: " + request.getLeadId()))
                : null;
        Deal deal = request.getDealId() != null
                ? dealRepository.findByIdWithDetails(request.getDealId())
                        .orElseThrow(() -> CrmException.notFound("Deal not found: " + request.getDealId()))
                : null;

        CommunicationMessage msg = new CommunicationMessage();
        msg.setChannel(request.getChannel());
        msg.setDirection(MessageDirection.OUTBOUND);
        msg.setStatus(DeliveryStatus.PENDING);
        msg.setRecipientAddress(request.getRecipientAddress().trim());
        msg.setSenderAddress(resolveSenderAddress(request.getChannel(), sender));
        msg.setSubject(trimToNull(request.getSubject()));
        msg.setBody(request.getBody().trim());
        msg.setDurationSeconds(request.getDurationSeconds());
        msg.setIdempotencyKey("out-" + UUID.randomUUID());
        msg.setContact(contact);
        msg.setLead(lead);
        msg.setDeal(deal);
        msg.setSentBy(sender);
        msg.setAssignedTo(contact != null && contact.getOwner() != null ? contact.getOwner() : sender);

        msg = messageRepository.save(msg);

        GatewayDispatchResult result = communicationGateway.send(
                msg,
                request.getTemplateName(),
                request.getTemplateLanguage()
        );
        msg.setProviderMessageId(result.getProviderMessageId());
        msg.setDispatchedAt(result.getDispatchedAt());
        msg.setErrorMessage(result.getErrorMessage());

        if (result.isSuccess()) {
            if (msg.getChannel() == CommunicationChannel.PHONE) {
                msg.setStatus(DeliveryStatus.DELIVERED);
                msg.setDeliveredAt(result.getDispatchedAt());
            } else {
                msg.setStatus(result.getStatus() != null ? result.getStatus() : DeliveryStatus.SENT);
            }
        } else {
            msg.setStatus(DeliveryStatus.FAILED);
        }

        CommunicationMessage saved = messageRepository.save(msg);
        auditLogService.log(
                sender,
                "COMMUNICATION_SENT",
                "CommunicationMessage",
                saved.getId(),
                saved.getChannel() + " message dispatched to " + saved.getRecipientAddress()
                        + " (" + saved.getStatus() + ")",
                ipAddress
        );
        return mapper.toResponse(saved);
    }

    /**
     * Dispatches an outbound SMTP email (optionally with an attachment) from commercial, billing,
     * or campaign modules while recording it in the Module 10 Omnichannel Inbox and audit logs.
     */
    @Transactional
    public CommunicationMessageResponse sendEmailWithAttachment(
            String recipientEmail,
            String subject,
            String body,
            Contact contact,
            Lead lead,
            Deal deal,
            String attachmentName,
            byte[] attachmentBytes,
            String attachmentMimeType,
            CustomUserDetails currentUser,
            String ipAddress
    ) {
        if (isBlank(recipientEmail) || !recipientEmail.contains("@")) {
            throw CrmException.badRequest("Valid recipient email address is required");
        }
        if (isBlank(body)) {
            throw CrmException.badRequest("Email body cannot be empty");
        }

        User sender = userRepository.findByIdWithDetails(currentUser.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        CommunicationMessage msg = new CommunicationMessage();
        msg.setChannel(CommunicationChannel.EMAIL);
        msg.setDirection(MessageDirection.OUTBOUND);
        msg.setStatus(DeliveryStatus.PENDING);
        msg.setRecipientAddress(recipientEmail.trim());
        msg.setSenderAddress(resolveSenderAddress(CommunicationChannel.EMAIL, sender));
        msg.setSubject(trimToNull(subject));
        msg.setBody(body.trim());
        msg.setIdempotencyKey("out-" + UUID.randomUUID());
        msg.setContact(contact);
        msg.setLead(lead);
        msg.setDeal(deal);
        msg.setSentBy(sender);
        msg.setAssignedTo(contact != null && contact.getOwner() != null ? contact.getOwner() : sender);

        msg = messageRepository.save(msg);

        GatewayDispatchResult result = (attachmentBytes != null && attachmentBytes.length > 0 && !isBlank(attachmentName))
                ? communicationGateway.sendWithAttachment(msg, attachmentName, attachmentBytes, attachmentMimeType)
                : communicationGateway.send(msg);

        msg.setProviderMessageId(result.getProviderMessageId());
        msg.setDispatchedAt(result.getDispatchedAt());
        msg.setErrorMessage(result.getErrorMessage());
        msg.setStatus(result.isSuccess()
                ? (result.getStatus() != null ? result.getStatus() : DeliveryStatus.SENT)
                : DeliveryStatus.FAILED);

        CommunicationMessage saved = messageRepository.save(msg);
        auditLogService.log(
                sender,
                "COMMUNICATION_SENT",
                "CommunicationMessage",
                saved.getId(),
                "EMAIL dispatched to " + saved.getRecipientAddress() + " (" + saved.getStatus() + ")",
                ipAddress
        );
        return mapper.toResponse(saved);
    }

    @Transactional(noRollbackFor = CrmException.class)
    public CommunicationMessageResponse processInboundWebhook(String rawPayload, String signatureHeader) {
        if (!signatureVerifier.isValid(rawPayload, signatureHeader)) {
            saveWebhookLog(
                    "OMNICHANNEL_WEBHOOK",
                    "INBOUND_MESSAGE",
                    null,
                    signatureHeader,
                    false,
                    WebhookProcessingStatus.REJECTED_SIGNATURE,
                    rawPayload,
                    "Invalid HMAC-SHA256 webhook signature"
            );
            throw CrmException.unauthorized("Invalid webhook signature");
        }

        InboundWebhookPayload payload = parseJson(rawPayload, InboundWebhookPayload.class, "INBOUND_MESSAGE", signatureHeader);
        validateInboundPayload(payload);

        if (webhookLogRepository.existsByExternalEventId(payload.getExternalEventId())) {
            CommunicationMessage existing = messageRepository.findByIdempotencyKey(payload.getExternalEventId())
                    .orElseGet(() -> payload.getProviderMessageId() != null
                            ? messageRepository.findByProviderMessageId(payload.getProviderMessageId()).orElse(null)
                            : null);
            if (existing != null) {
                return mapper.toResponse(existing);
            }
            throw CrmException.conflict("Duplicate webhook event already processed: " + payload.getExternalEventId());
        }

        Contact contact = resolveContactForInbound(payload);
        User assignee = resolveAssigneeForInbound(payload, contact);

        CommunicationMessage msg = new CommunicationMessage();
        msg.setChannel(payload.getChannel());
        msg.setDirection(MessageDirection.INBOUND);
        msg.setStatus(DeliveryStatus.RECEIVED);
        msg.setSenderAddress(payload.getSenderAddress().trim());
        msg.setRecipientAddress(
                trimToNull(payload.getRecipientAddress()) != null
                        ? payload.getRecipientAddress().trim()
                        : resolveDefaultInboxAddress(payload.getChannel())
        );
        msg.setSubject(trimToNull(payload.getSubject()));
        msg.setBody(payload.getBody().trim());
        msg.setProviderMessageId(
                trimToNull(payload.getProviderMessageId()) != null
                        ? payload.getProviderMessageId().trim()
                        : "inb-" + UUID.randomUUID()
        );
        msg.setIdempotencyKey(payload.getExternalEventId().trim());
        msg.setWebhookSignatureValid(true);
        msg.setContact(contact);
        msg.setAssignedTo(assignee);
        msg.setDispatchedAt(Instant.now());
        msg.setDeliveredAt(Instant.now());

        CommunicationMessage saved = messageRepository.save(msg);

        saveWebhookLog(
                payload.getChannel().name(),
                "INBOUND_MESSAGE",
                payload.getExternalEventId().trim(),
                signatureHeader,
                true,
                WebhookProcessingStatus.PROCESSED,
                rawPayload,
                null
        );

        if (assignee != null) {
            notificationService.createNotification(
                    assignee.getId(),
                    "New " + payload.getChannel().name() + " message received",
                    "From " + saved.getSenderAddress() + ": " + preview(saved.getBody()),
                    NotificationType.COMMUNICATION_RECEIVED,
                    "CommunicationMessage",
                    saved.getId()
            );
        }

        auditLogService.logSystem(
                "COMMUNICATION_WEBHOOK_INBOUND",
                "CommunicationMessage",
                saved.getId(),
                "Inbound " + saved.getChannel() + " message recorded from " + saved.getSenderAddress()
        );

        return mapper.toResponse(saved);
    }

    @Transactional(noRollbackFor = CrmException.class)
    public CommunicationMessageResponse processDeliveryReceipt(String rawPayload, String signatureHeader) {
        if (!signatureVerifier.isValid(rawPayload, signatureHeader)) {
            saveWebhookLog(
                    "OMNICHANNEL_WEBHOOK",
                    "DELIVERY_RECEIPT",
                    null,
                    signatureHeader,
                    false,
                    WebhookProcessingStatus.REJECTED_SIGNATURE,
                    rawPayload,
                    "Invalid HMAC-SHA256 webhook signature"
            );
            throw CrmException.unauthorized("Invalid webhook signature");
        }

        DeliveryReceiptWebhookRequest receipt = parseJson(
                rawPayload,
                DeliveryReceiptWebhookRequest.class,
                "DELIVERY_RECEIPT",
                signatureHeader
        );
        if (isBlank(receipt.getExternalEventId()) || isBlank(receipt.getProviderMessageId()) || receipt.getStatus() == null) {
            throw CrmException.badRequest("externalEventId, providerMessageId, and status are required");
        }

        if (webhookLogRepository.existsByExternalEventId(receipt.getExternalEventId())) {
            CommunicationMessage existing = messageRepository.findByProviderMessageId(receipt.getProviderMessageId())
                    .orElseThrow(() -> CrmException.notFound(
                            "Message not found for providerMessageId: " + receipt.getProviderMessageId()));
            return mapper.toResponse(existing);
        }

        CommunicationMessage msg = messageRepository.findByProviderMessageId(receipt.getProviderMessageId().trim())
                .orElseThrow(() -> CrmException.notFound(
                        "Message not found for providerMessageId: " + receipt.getProviderMessageId()));

        Instant now = Instant.now();
        msg.setStatus(receipt.getStatus());
        msg.setErrorMessage(trimToNull(receipt.getErrorMessage()));
        if (receipt.getStatus() == DeliveryStatus.DELIVERED && msg.getDeliveredAt() == null) {
            msg.setDeliveredAt(now);
        } else if (receipt.getStatus() == DeliveryStatus.READ) {
            if (msg.getDeliveredAt() == null) {
                msg.setDeliveredAt(now);
            }
            msg.setReadAt(now);
        }

        CommunicationMessage saved = messageRepository.save(msg);
        saveWebhookLog(
                saved.getChannel().name(),
                "DELIVERY_RECEIPT",
                receipt.getExternalEventId().trim(),
                signatureHeader,
                true,
                WebhookProcessingStatus.PROCESSED,
                rawPayload,
                null
        );

        return mapper.toResponse(saved);
    }

    @Transactional(noRollbackFor = CrmException.class)
    public CommunicationMessageResponse simulateInboundWebhook(
            InboundWebhookPayload payload,
            CustomUserDetails currentUser
    ) {
        if (isBlank(payload.getExternalEventId())) {
            payload.setExternalEventId("sim-in-" + UUID.randomUUID());
        }
        if (payload.getAssignedToId() == null && currentUser != null) {
            payload.setAssignedToId(currentUser.getId());
        }
        String rawJson = toJson(payload);
        String signature = "sha256=" + signatureVerifier.computeHexSignature(rawJson);
        return processInboundWebhook(rawJson, signature);
    }

    @Transactional(noRollbackFor = CrmException.class)
    public CommunicationMessageResponse simulateDeliveryReceipt(DeliveryReceiptWebhookRequest receipt) {
        if (isBlank(receipt.getExternalEventId())) {
            receipt.setExternalEventId("sim-rcpt-" + UUID.randomUUID());
        }
        String rawJson = toJson(receipt);
        String signature = "sha256=" + signatureVerifier.computeHexSignature(rawJson);
        return processDeliveryReceipt(rawJson, signature);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CommunicationMessageResponse> listMessages(
            String search,
            CommunicationChannel channel,
            MessageDirection direction,
            DeliveryStatus status,
            Long contactId,
            CustomUserDetails currentUser,
            Pageable pageable
    ) {
        ScopeFilter scope = resolveScope(currentUser);
        String normalizedSearch = trimToNull(search);
        boolean excludeSuperAdmin = currentUser.getRoleName() != RoleName.SUPER_ADMIN;
        Page<CommunicationMessage> page = messageRepository.searchMessages(
                normalizedSearch,
                channel,
                direction,
                status,
                contactId,
                scope.userScopeId(),
                scope.teamLeadScopeId(),
                excludeSuperAdmin,
                pageable
        );
        List<CommunicationMessageResponse> items = page.getContent().stream()
                .map(mapper::toResponse)
                .toList();

        return PagedResponse.<CommunicationMessageResponse>builder()
                .content(items)
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public CommunicationMessageResponse getMessageById(Long id, CustomUserDetails currentUser) {
        CommunicationMessage msg = messageRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Communication message not found: " + id));
        assertCanAccess(msg, currentUser);
        return mapper.toResponse(msg);
    }

    @Transactional(readOnly = true)
    public CommunicationSummaryResponse getSummary(CustomUserDetails currentUser) {
        ScopeFilter scope = resolveScope(currentUser);
        boolean excludeSuperAdmin = currentUser.getRoleName() != RoleName.SUPER_ADMIN;
        List<Object[]> rows = messageRepository.summarizeCounts(scope.userScopeId(), scope.teamLeadScopeId(), excludeSuperAdmin);

        long total = 0;
        long outbound = 0;
        long inbound = 0;
        long deliveredOrRead = 0;
        long failed = 0;
        long whatsapp = 0;
        long email = 0;
        long sms = 0;
        long phone = 0;

        for (Object[] row : rows) {
            CommunicationChannel ch = (CommunicationChannel) row[0];
            MessageDirection dir = (MessageDirection) row[1];
            DeliveryStatus st = (DeliveryStatus) row[2];
            long count = ((Number) row[3]).longValue();

            total += count;
            if (dir == MessageDirection.OUTBOUND) outbound += count;
            if (dir == MessageDirection.INBOUND) inbound += count;
            if (st == DeliveryStatus.DELIVERED || st == DeliveryStatus.READ) deliveredOrRead += count;
            if (st == DeliveryStatus.FAILED) failed += count;
            if (ch == CommunicationChannel.WHATSAPP) whatsapp += count;
            if (ch == CommunicationChannel.EMAIL) email += count;
            if (ch == CommunicationChannel.SMS) sms += count;
            if (ch == CommunicationChannel.PHONE) phone += count;
        }

        return CommunicationSummaryResponse.builder()
                .totalMessages(total)
                .outboundCount(outbound)
                .inboundCount(inbound)
                .deliveredOrReadCount(deliveredOrRead)
                .failedCount(failed)
                .whatsappCount(whatsapp)
                .emailCount(email)
                .smsCount(sms)
                .phoneCount(phone)
                .gatewayMode(communicationGateway.modeName())
                .build();
    }

    @Transactional
    public CommunicationMessageResponse assignConversation(
            Long id,
            AssignConversationRequest request,
            CustomUserDetails currentUser,
            String ipAddress
    ) {
        CommunicationMessage msg = messageRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Communication message not found: " + id));
        assertCanAccess(msg, currentUser);

        User actor = userRepository.findByIdWithDetails(currentUser.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        User assignee = userRepository.findByIdWithDetails(request.getAssignedToId())
                .orElseThrow(() -> CrmException.notFound("Assignee user not found: " + request.getAssignedToId()));

        if (currentUser.getRoleName() != RoleName.SUPER_ADMIN && assignee.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You cannot assign conversations to a Super Admin");
        }

        if (currentUser.getRoleName() == RoleName.TEAM_LEAD) {
            boolean sameTeam = currentUser.getTeamId() != null
                    && assignee.getTeam() != null
                    && currentUser.getTeamId().equals(assignee.getTeam().getId());
            boolean directReport = assignee.getManager() != null
                    && currentUser.getId().equals(assignee.getManager().getId());
            boolean selfAssign = currentUser.getId().equals(assignee.getId());
            if (!sameTeam && !directReport && !selfAssign) {
                throw CrmException.forbidden("Team leads can only assign conversations within their team");
            }
        }

        msg.setAssignedTo(assignee);
        CommunicationMessage saved = messageRepository.save(msg);

        if (!assignee.getId().equals(actor.getId())) {
            notificationService.createNotification(
                    assignee.getId(),
                    "Conversation assigned to you",
                    actor.getFullName() + " assigned a " + saved.getChannel() + " thread (" + saved.getRecipientAddress() + ")",
                    NotificationType.COMMUNICATION_RECEIVED,
                    "CommunicationMessage",
                    saved.getId()
            );
        }

        auditLogService.log(
                actor,
                "COMMUNICATION_ASSIGNED",
                "CommunicationMessage",
                saved.getId(),
                "Assigned communication #" + saved.getId() + " to " + assignee.getFullName(),
                ipAddress
        );
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public String verifyWhatsAppChallenge(String mode, String verifyToken, String challenge) {
        String configured = properties.getWhatsapp() != null ? properties.getWhatsapp().getVerifyToken() : null;
        if (!"subscribe".equals(mode) || configured == null || configured.isBlank() || !configured.equals(verifyToken)) {
            throw CrmException.forbidden("WhatsApp webhook verification failed");
        }
        return challenge != null ? challenge : "";
    }

    @Transactional(noRollbackFor = CrmException.class)
    public int processMetaWhatsAppWebhook(String rawPayload, String hubSignature256) {
        if (!signatureVerifier.isValidForMeta(rawPayload, hubSignature256)) {
            saveWebhookLog(
                    "META_WHATSAPP",
                    "META_WEBHOOK_EVENT",
                    null,
                    hubSignature256,
                    false,
                    WebhookProcessingStatus.REJECTED_SIGNATURE,
                    rawPayload,
                    "Invalid Meta X-Hub-Signature-256"
            );
            throw CrmException.unauthorized("Invalid webhook signature");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawPayload);
        } catch (JacksonException ex) {
            saveWebhookLog(
                    "META_WHATSAPP",
                    "META_WEBHOOK_EVENT",
                    null,
                    hubSignature256,
                    true,
                    WebhookProcessingStatus.FAILED,
                    rawPayload,
                    "Malformed Meta webhook JSON: " + ex.getMessage()
            );
            throw CrmException.badRequest("Malformed webhook JSON payload");
        }

        int processed = 0;
        for (JsonNode entry : root.path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                JsonNode value = change.path("value");
                String displayPhone = trimToNull(value.path("metadata").path("display_phone_number").asString(""));

                for (JsonNode msgNode : value.path("messages")) {
                    if (handleMetaInboundMessage(msgNode, displayPhone, hubSignature256, rawPayload)) {
                        processed++;
                    }
                }

                for (JsonNode statusNode : value.path("statuses")) {
                    if (handleMetaStatusReceipt(statusNode, hubSignature256, rawPayload)) {
                        processed++;
                    }
                }
            }
        }
        return processed;
    }

    private boolean handleMetaInboundMessage(
            JsonNode msgNode,
            String displayPhone,
            String signatureHeader,
            String rawPayload
    ) {
        String wamid = trimToNull(msgNode.path("id").asString(""));
        String from = trimToNull(msgNode.path("from").asString(""));
        if (wamid == null || from == null) {
            return false;
        }
        String externalEventId = "meta-msg-" + wamid;
        if (webhookLogRepository.existsByExternalEventId(externalEventId)) {
            return false;
        }

        String msgType = msgNode.path("type").asString("text");
        String body = trimToNull(msgNode.path("text").path("body").asString(""));
        if (body == null) {
            body = trimToNull(msgNode.path("button").path("text").asString(""));
        }
        if (body == null) {
            body = "[" + msgType.toUpperCase() + " message received via WhatsApp]";
        }

        InboundWebhookPayload synthetic = new InboundWebhookPayload();
        synthetic.setChannel(CommunicationChannel.WHATSAPP);
        synthetic.setSenderAddress(from);
        Contact contact = resolveContactForInbound(synthetic);
        User assignee = contact != null ? contact.getOwner() : null;

        CommunicationMessage msg = new CommunicationMessage();
        msg.setChannel(CommunicationChannel.WHATSAPP);
        msg.setDirection(MessageDirection.INBOUND);
        msg.setStatus(DeliveryStatus.RECEIVED);
        msg.setSenderAddress(from);
        msg.setRecipientAddress(displayPhone != null ? displayPhone : resolveDefaultInboxAddress(CommunicationChannel.WHATSAPP));
        msg.setBody(body);
        msg.setProviderMessageId(wamid);
        msg.setIdempotencyKey(externalEventId);
        msg.setWebhookSignatureValid(true);
        msg.setContact(contact);
        msg.setAssignedTo(assignee);
        msg.setDispatchedAt(Instant.now());
        msg.setDeliveredAt(Instant.now());

        CommunicationMessage saved = messageRepository.save(msg);
        saveWebhookLog(
                "META_WHATSAPP",
                "INBOUND_MESSAGE",
                externalEventId,
                signatureHeader,
                true,
                WebhookProcessingStatus.PROCESSED,
                rawPayload,
                null
        );

        if (assignee != null) {
            notificationService.createNotification(
                    assignee.getId(),
                    "New WHATSAPP message received",
                    "From " + saved.getSenderAddress() + ": " + preview(saved.getBody()),
                    NotificationType.COMMUNICATION_RECEIVED,
                    "CommunicationMessage",
                    saved.getId()
            );
        }
        return true;
    }

    private boolean handleMetaStatusReceipt(JsonNode statusNode, String signatureHeader, String rawPayload) {
        String wamid = trimToNull(statusNode.path("id").asString(""));
        String statusStr = statusNode.path("status").asString("").trim().toUpperCase();
        if (wamid == null || statusStr.isEmpty()) {
            return false;
        }
        DeliveryStatus mappedStatus;
        try {
            mappedStatus = DeliveryStatus.valueOf(statusStr);
        } catch (IllegalArgumentException ex) {
            return false;
        }

        String externalEventId = "meta-st-" + wamid + "-" + mappedStatus.name();
        if (webhookLogRepository.existsByExternalEventId(externalEventId)) {
            return false;
        }

        Optional<CommunicationMessage> found = messageRepository.findByProviderMessageId(wamid);
        if (found.isEmpty()) {
            return false;
        }

        CommunicationMessage msg = found.get();
        Instant now = Instant.now();
        msg.setStatus(mappedStatus);
        if (mappedStatus == DeliveryStatus.DELIVERED && msg.getDeliveredAt() == null) {
            msg.setDeliveredAt(now);
        } else if (mappedStatus == DeliveryStatus.READ) {
            if (msg.getDeliveredAt() == null) {
                msg.setDeliveredAt(now);
            }
            msg.setReadAt(now);
        } else if (mappedStatus == DeliveryStatus.FAILED) {
            String err = trimToNull(statusNode.path("errors").path(0).path("message").asString(""));
            if (err == null) {
                err = trimToNull(statusNode.path("errors").path(0).path("title").asString(""));
            }
            msg.setErrorMessage(err);
        }

        messageRepository.save(msg);
        saveWebhookLog(
                "META_WHATSAPP",
                "DELIVERY_RECEIPT",
                externalEventId,
                signatureHeader,
                true,
                WebhookProcessingStatus.PROCESSED,
                rawPayload,
                null
        );
        return true;
    }

    @Transactional(noRollbackFor = CrmException.class)
    public void processTwilioWebhook(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            throw CrmException.badRequest("Empty Twilio webhook payload");
        }
        String sid = trimToNull(params.getOrDefault("MessageSid", params.get("SmsSid")));
        if (sid == null) {
            throw CrmException.badRequest("Missing Twilio MessageSid");
        }
        String messageStatus = params.getOrDefault("MessageStatus", params.getOrDefault("SmsStatus", "")).trim().toLowerCase();
        String rawPayload = toJson(params);
        String body = trimToNull(params.get("Body"));
        String from = stripWhatsAppPrefix(params.get("From"));
        String to = stripWhatsAppPrefix(params.get("To"));

        // Inbound WhatsApp message from Twilio
        if (body != null && ("received".equals(messageStatus) || messageStatus.isEmpty())) {
            String externalEventId = "twilio-in-" + sid;
            if (webhookLogRepository.existsByExternalEventId(externalEventId)) {
                return;
            }

            InboundWebhookPayload synthetic = new InboundWebhookPayload();
            synthetic.setChannel(CommunicationChannel.WHATSAPP);
            synthetic.setSenderAddress(from != null ? from : "unknown");
            Contact contact = resolveContactForInbound(synthetic);
            User assignee = contact != null ? contact.getOwner() : null;

            CommunicationMessage msg = new CommunicationMessage();
            msg.setChannel(CommunicationChannel.WHATSAPP);
            msg.setDirection(MessageDirection.INBOUND);
            msg.setStatus(DeliveryStatus.RECEIVED);
            msg.setSenderAddress(from != null ? from : "unknown");
            msg.setRecipientAddress(to != null ? to : resolveDefaultInboxAddress(CommunicationChannel.WHATSAPP));
            msg.setBody(body);
            msg.setProviderMessageId(sid);
            msg.setIdempotencyKey(externalEventId);
            msg.setWebhookSignatureValid(true);
            msg.setContact(contact);
            msg.setAssignedTo(assignee);
            msg.setDispatchedAt(Instant.now());
            msg.setDeliveredAt(Instant.now());

            CommunicationMessage saved = messageRepository.save(msg);
            saveWebhookLog(
                    "TWILIO_WHATSAPP",
                    "INBOUND_MESSAGE",
                    externalEventId,
                    null,
                    true,
                    WebhookProcessingStatus.PROCESSED,
                    rawPayload,
                    null
            );

            if (assignee != null) {
                notificationService.createNotification(
                        assignee.getId(),
                        "New WHATSAPP message received",
                        "From " + saved.getSenderAddress() + ": " + preview(saved.getBody()),
                        NotificationType.COMMUNICATION_RECEIVED,
                        "CommunicationMessage",
                        saved.getId()
                );
            }
            return;
        }

        // Status callback update (sent, delivered, read, failed, undelivered)
        DeliveryStatus mapped = mapTwilioStatus(messageStatus);
        if (mapped == null) {
            return;
        }
        String externalEventId = "twilio-st-" + sid + "-" + mapped.name();
        if (webhookLogRepository.existsByExternalEventId(externalEventId)) {
            return;
        }

        Optional<CommunicationMessage> found = messageRepository.findByProviderMessageId(sid);
        if (found.isEmpty()) {
            return;
        }
        CommunicationMessage msg = found.get();
        Instant now = Instant.now();
        msg.setStatus(mapped);
        if (mapped == DeliveryStatus.DELIVERED && msg.getDeliveredAt() == null) {
            msg.setDeliveredAt(now);
        } else if (mapped == DeliveryStatus.READ) {
            if (msg.getDeliveredAt() == null) {
                msg.setDeliveredAt(now);
            }
            msg.setReadAt(now);
        } else if (mapped == DeliveryStatus.FAILED) {
            String errCode = trimToNull(params.get("ErrorCode"));
            String errMsg = trimToNull(params.get("ErrorMessage"));
            msg.setErrorMessage(errCode != null
                    ? "Twilio error " + errCode + (errMsg != null ? ": " + errMsg : "")
                    : errMsg);
        }

        messageRepository.save(msg);
        saveWebhookLog(
                "TWILIO_WHATSAPP",
                "DELIVERY_RECEIPT",
                externalEventId,
                null,
                true,
                WebhookProcessingStatus.PROCESSED,
                rawPayload,
                null
        );
    }

    private DeliveryStatus mapTwilioStatus(String raw) {
        return switch (raw) {
            case "sent", "queued", "sending" -> DeliveryStatus.SENT;
            case "delivered" -> DeliveryStatus.DELIVERED;
            case "read" -> DeliveryStatus.READ;
            case "failed", "undelivered" -> DeliveryStatus.FAILED;
            default -> null;
        };
    }

    private String stripWhatsAppPrefix(String address) {
        String cleaned = trimToNull(address);
        if (cleaned == null) return null;
        return cleaned.replaceFirst("(?i)^whatsapp:", "");
    }

    @Transactional(readOnly = true)
    public PagedResponse<WebhookLogResponse> listWebhookLogs(Pageable pageable) {
        Page<CommunicationWebhookLog> page = webhookLogRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PagedResponse.<WebhookLogResponse>builder()
                .content(page.getContent().stream().map(mapper::toWebhookLogResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    private void assertCanAccess(CommunicationMessage msg, CustomUserDetails currentUser) {
        RoleName role = currentUser.getRoleName();
        if (role == RoleName.SUPER_ADMIN) {
            return;
        }
        boolean ownedBySuperAdmin = (msg.getAssignedTo() != null && msg.getAssignedTo().getRoleName() == RoleName.SUPER_ADMIN)
                || (msg.getAssignedTo() == null && msg.getSentBy() != null && msg.getSentBy().getRoleName() == RoleName.SUPER_ADMIN);
        if (ownedBySuperAdmin) {
            throw CrmException.forbidden("Super Admin communications are restricted to Super Admin");
        }
        if (role == RoleName.ADMIN) {
            return;
        }
        Long uid = currentUser.getId();
        if (role == RoleName.EMPLOYEE) {
            boolean owns = (msg.getAssignedTo() != null && uid.equals(msg.getAssignedTo().getId()))
                    || (msg.getSentBy() != null && uid.equals(msg.getSentBy().getId()));
            if (!owns) {
                throw CrmException.forbidden("You do not have permission to access this communication");
            }
            return;
        }
        if (role == RoleName.TEAM_LEAD) {
            boolean inTeamScope = isUserInTeamLeadScope(msg.getAssignedTo(), uid, currentUser.getTeamId())
                    || isUserInTeamLeadScope(msg.getSentBy(), uid, currentUser.getTeamId());
            if (!inTeamScope) {
                throw CrmException.forbidden("You do not have permission to access this team communication");
            }
        }
    }

    private boolean isUserInTeamLeadScope(User user, Long leadId, Long leadTeamId) {
        if (user == null) {
            return false;
        }
        if (leadId.equals(user.getId())) {
            return true;
        }
        if (user.getManager() != null && leadId.equals(user.getManager().getId())) {
            return true;
        }
        return leadTeamId != null && user.getTeam() != null && leadTeamId.equals(user.getTeam().getId());
    }

    private ScopeFilter resolveScope(CustomUserDetails currentUser) {
        if (currentUser.getRoleName() == RoleName.SUPER_ADMIN || currentUser.getRoleName() == RoleName.ADMIN) {
            return new ScopeFilter(null, null);
        }
        if (currentUser.getRoleName() == RoleName.TEAM_LEAD) {
            return new ScopeFilter(null, currentUser.getId());
        }
        return new ScopeFilter(currentUser.getId(), null);
    }

    private Contact resolveContactForInbound(InboundWebhookPayload payload) {
        if (payload.getContactId() != null) {
            return contactRepository.findByIdWithDetails(payload.getContactId()).orElse(null);
        }
        String sender = payload.getSenderAddress().trim();
        if (payload.getChannel() == CommunicationChannel.EMAIL) {
            return contactRepository.findByEmailIgnoreCase(sender).orElse(null);
        }
        return contactRepository.findFirstByPhone(sender)
                .or(() -> contactRepository.findFirstByPhone(sender.startsWith("+") ? sender.substring(1) : "+" + sender))
                .orElse(null);
    }

    private User resolveAssigneeForInbound(InboundWebhookPayload payload, Contact contact) {
        if (payload.getAssignedToId() != null) {
            return userRepository.findByIdWithDetails(payload.getAssignedToId()).orElse(null);
        }
        if (contact != null && contact.getOwner() != null) {
            return contact.getOwner();
        }
        return null;
    }

    private String resolveSenderAddress(CommunicationChannel channel, User sender) {
        if (channel == CommunicationChannel.EMAIL) {
            String fallback = sender.getEmail() != null ? sender.getEmail() : properties.getDefaultSenderEmail();
            return communicationGateway.resolveSenderAddress(channel, fallback);
        }
        if (channel == CommunicationChannel.WHATSAPP && properties.isTwilioWhatsAppLiveReady()) {
            String from = stripWhatsAppPrefix(properties.getTwilio().getWhatsappFrom());
            if (from != null) {
                return from;
            }
        }
        return sender.getPhone() != null && !sender.getPhone().isBlank()
                ? sender.getPhone()
                : properties.getDefaultSenderPhone();
    }

    private String resolveDefaultInboxAddress(CommunicationChannel channel) {
        return channel == CommunicationChannel.EMAIL
                ? properties.getDefaultSenderEmail()
                : properties.getDefaultSenderPhone();
    }

    private void validateInboundPayload(InboundWebhookPayload payload) {
        if (isBlank(payload.getExternalEventId())
                || payload.getChannel() == null
                || isBlank(payload.getSenderAddress())
                || isBlank(payload.getBody())) {
            throw CrmException.badRequest("externalEventId, channel, senderAddress, and body are required");
        }
    }

    private <T> T parseJson(String rawPayload, Class<T> type, String eventType, String signatureHeader) {
        try {
            return objectMapper.readValue(rawPayload, type);
        } catch (JacksonException ex) {
            saveWebhookLog(
                    "OMNICHANNEL_WEBHOOK",
                    eventType,
                    null,
                    signatureHeader,
                    true,
                    WebhookProcessingStatus.FAILED,
                    rawPayload,
                    "Malformed JSON webhook payload: " + ex.getMessage()
            );
            throw CrmException.badRequest("Malformed webhook JSON payload");
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Failed to serialize webhook payload", ex);
        }
    }

    private void saveWebhookLog(
            String provider,
            String eventType,
            String externalEventId,
            String signatureHeader,
            boolean signatureValid,
            WebhookProcessingStatus processingStatus,
            String payloadJson,
            String errorDetail
    ) {
        CommunicationWebhookLog log = new CommunicationWebhookLog();
        log.setProvider(provider);
        log.setEventType(eventType);
        log.setExternalEventId(externalEventId);
        log.setSignatureHeader(trimToNull(signatureHeader));
        log.setSignatureValid(signatureValid);
        log.setProcessingStatus(processingStatus);
        log.setPayloadJson(payloadJson != null ? payloadJson : "{}");
        log.setErrorDetail(trimToNull(errorDetail));
        webhookLogRepository.save(log);
    }

    private String preview(String body) {
        if (body == null) return "";
        String clean = body.trim().replaceAll("\\s+", " ");
        return clean.length() > 90 ? clean.substring(0, 87) + "..." : clean;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private record ScopeFilter(Long userScopeId, Long teamLeadScopeId) {}
}
