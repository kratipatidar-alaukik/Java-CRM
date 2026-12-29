package com.crm.backend.modules.module10_communication_webhooks.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.AssignConversationRequest;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationSummaryResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.DeliveryReceiptWebhookRequest;
import com.crm.backend.modules.module10_communication_webhooks.dto.InboundWebhookPayload;
import com.crm.backend.modules.module10_communication_webhooks.dto.SendCommunicationRequest;
import com.crm.backend.modules.module10_communication_webhooks.dto.WebhookLogResponse;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import com.crm.backend.modules.module10_communication_webhooks.entity.MessageDirection;
import com.crm.backend.modules.module10_communication_webhooks.service.CommunicationService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/communications")
@RequiredArgsConstructor
@Tag(name = "Communications & Webhooks", description = "Omnichannel messaging, call logging, delivery receipts, and HMAC webhook receivers")
public class CommunicationController {

    private final CommunicationService communicationService;

    @PostMapping("/send")
    @Operation(summary = "Send an outbound WhatsApp, Email, SMS message or log a Phone call")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> sendMessage(
            @Valid @RequestBody SendCommunicationRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CommunicationMessageResponse response = communicationService.sendMessage(
                request,
                currentUser,
                extractClientIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Communication dispatched successfully", response));
    }

    @GetMapping
    @Operation(summary = "List and filter omnichannel communications within role hierarchy")
    public ResponseEntity<ApiResponse<PagedResponse<CommunicationMessageResponse>>> listMessages(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) CommunicationChannel channel,
            @RequestParam(required = false) MessageDirection direction,
            @RequestParam(required = false) DeliveryStatus status,
            @RequestParam(required = false) Long contactId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.ok(
                "Communications retrieved",
                communicationService.listMessages(search, channel, direction, status, contactId, currentUser, pageable)
        ));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get omnichannel communication summary metrics")
    public ResponseEntity<ApiResponse<CommunicationSummaryResponse>> getSummary(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Communication summary retrieved",
                communicationService.getSummary(currentUser)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single communication message by ID")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> getMessageById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Communication retrieved",
                communicationService.getMessageById(id, currentUser)
        ));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Assign a communication thread to a team member")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> assignConversation(
            @PathVariable Long id,
            @Valid @RequestBody AssignConversationRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Conversation assigned successfully",
                communicationService.assignConversation(id, request, currentUser, extractClientIp(httpRequest))
        ));
    }

    @PostMapping("/simulate-inbound")
    @Operation(summary = "Simulate an HMAC-signed inbound webhook reply for local demo verification")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> simulateInbound(
            @Valid @RequestBody InboundWebhookPayload payload,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        CommunicationMessageResponse response = communicationService.simulateInboundWebhook(payload, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Simulated inbound message processed", response));
    }

    @PostMapping("/simulate-receipt")
    @Operation(summary = "Simulate an HMAC-signed delivery receipt update (DELIVERED/READ/FAILED)")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> simulateReceipt(
            @Valid @RequestBody DeliveryReceiptWebhookRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Simulated delivery receipt applied",
                communicationService.simulateDeliveryReceipt(request)
        ));
    }

    @PostMapping("/webhooks/inbound")
    @Operation(summary = "Public HMAC-SHA256 verified inbound webhook endpoint")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> receiveInboundWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-CRM-Signature", required = false) String crmSignature,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String hubSignature
    ) {
        String signature = crmSignature != null ? crmSignature : hubSignature;
        CommunicationMessageResponse response = communicationService.processInboundWebhook(rawPayload, signature);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Inbound webhook processed", response));
    }

    @PostMapping("/webhooks/receipt")
    @Operation(summary = "Public HMAC-SHA256 verified delivery receipt webhook endpoint")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> receiveReceiptWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-CRM-Signature", required = false) String crmSignature,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String hubSignature
    ) {
        String signature = crmSignature != null ? crmSignature : hubSignature;
        CommunicationMessageResponse response = communicationService.processDeliveryReceipt(rawPayload, signature);
        return ResponseEntity.ok(ApiResponse.ok("Delivery receipt webhook processed", response));
    }

    @GetMapping("/webhooks/whatsapp")
    @Operation(summary = "Meta WhatsApp Cloud API webhook verification handshake")
    public ResponseEntity<String> verifyWhatsAppWebhook(
            @RequestParam("hub.mode") String mode,
            @RequestParam("hub.verify_token") String verifyToken,
            @RequestParam("hub.challenge") String challenge
    ) {
        String verifiedChallenge = communicationService.verifyWhatsAppChallenge(mode, verifyToken, challenge);
        return ResponseEntity.ok(verifiedChallenge);
    }

    @PostMapping("/webhooks/whatsapp")
    @Operation(summary = "Meta WhatsApp Cloud API webhook event receiver (messages & status receipts)")
    public ResponseEntity<ApiResponse<Integer>> receiveMetaWhatsAppWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String hubSignature256
    ) {
        int processedCount = communicationService.processMetaWhatsAppWebhook(rawPayload, hubSignature256);
        return ResponseEntity.ok(ApiResponse.ok("WhatsApp webhook processed", processedCount));
    }

    @PostMapping(
            value = "/webhooks/twilio",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_XML_VALUE
    )
    @Operation(summary = "Twilio WhatsApp webhook receiver (inbound messages & status callbacks)")
    public ResponseEntity<String> receiveTwilioWebhook(@RequestParam Map<String, String> formParams) {
        communicationService.processTwilioWebhook(formParams);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body("<Response></Response>");
    }

    @GetMapping("/webhooks/logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "List inbound webhook verification and idempotency audit logs")
    public ResponseEntity<ApiResponse<PagedResponse<WebhookLogResponse>>> listWebhookLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.ok(
                "Webhook logs retrieved",
                communicationService.listWebhookLogs(pageable)
        ));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
