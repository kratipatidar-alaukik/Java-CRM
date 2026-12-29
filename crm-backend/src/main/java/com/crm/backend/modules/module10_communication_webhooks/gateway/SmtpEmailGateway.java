package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Live outbound email gateway backed by Spring Boot's {@link JavaMailSender} (SMTP / TLS).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmtpEmailGateway implements CommunicationGateway {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final CommunicationProperties properties;

    @Value("${spring.mail.host:}")
    private String smtpHost;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @Value("${spring.mail.password:}")
    private String smtpPassword;

    @Override
    public String modeName() {
        return "LIVE_SMTP_EMAIL";
    }

    /**
     * Returns true when LIVE mode, email SMTP flag, host/credentials, and JavaMailSender bean are ready.
     */
    public boolean isReady() {
        return mailSenderProvider.getIfAvailable() != null
                && properties.isEmailLiveReady(smtpHost, smtpUsername, smtpPassword);
    }

    @Override
    public String resolveSenderAddress(CommunicationChannel channel, String fallbackAddress) {
        if (channel == CommunicationChannel.EMAIL && isReady()) {
            return properties.resolveFromEmail(smtpUsername);
        }
        return fallbackAddress;
    }

    @Override
    public GatewayDispatchResult send(CommunicationMessage message) {
        return dispatchMimeEmail(message, null, null, null);
    }

    @Override
    public GatewayDispatchResult sendWithAttachment(
            CommunicationMessage message,
            String attachmentName,
            byte[] attachmentBytes,
            String attachmentMimeType
    ) {
        return dispatchMimeEmail(message, attachmentName, attachmentBytes, attachmentMimeType);
    }

    private GatewayDispatchResult dispatchMimeEmail(
            CommunicationMessage message,
            String attachmentName,
            byte[] attachmentBytes,
            String attachmentMimeType
    ) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || !properties.isEmailLiveReady(smtpHost, smtpUsername, smtpPassword)) {
            return failed("SMTP email gateway is not enabled or configured");
        }

        String recipient = message.getRecipientAddress() != null ? message.getRecipientAddress().trim() : "";
        if (!StringUtils.hasText(recipient) || !recipient.contains("@")) {
            return failed("Invalid recipient email address: " + recipient);
        }

        String fromAddress = properties.resolveFromEmail(smtpUsername);
        String fromName = properties.resolveFromName();
        String subject = StringUtils.hasText(message.getSubject())
                ? message.getSubject().trim()
                : "Message from " + fromName;
        String plainBody = message.getBody() != null ? message.getBody() : "";

        boolean hasAttachment = attachmentBytes != null && attachmentBytes.length > 0 && StringUtils.hasText(attachmentName);

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    hasAttachment ? MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED : MimeMessageHelper.MULTIPART_MODE_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            if (StringUtils.hasText(fromName)) {
                helper.setFrom(fromAddress, fromName);
            } else {
                helper.setFrom(fromAddress);
            }
            helper.setTo(recipient);

            String replyTo = properties.getEmail() != null ? properties.getEmail().getReplyTo() : null;
            if (StringUtils.hasText(replyTo) && !replyTo.trim().startsWith("YOUR_")) {
                helper.setReplyTo(replyTo.trim());
            } else {
                helper.setReplyTo(fromAddress);
            }

            helper.setSentDate(new Date());
            helper.setSubject(subject);
            helper.setText(plainBody, buildHtmlBody(fromName, subject, plainBody));

            if (hasAttachment) {
                String contentType = StringUtils.hasText(attachmentMimeType)
                        ? attachmentMimeType
                        : "application/octet-stream";
                helper.addAttachment(attachmentName.trim(), new ByteArrayResource(attachmentBytes), contentType);
            }

            mailSender.send(mimeMessage);

            String messageId = mimeMessage.getMessageID();
            if (!StringUtils.hasText(messageId)) {
                messageId = "SMTP-EMAIL-" + UUID.randomUUID();
            }

            log.info("[LIVE_SMTP_EMAIL] Sent email to {} subject='{}' attachment='{}' messageId={}",
                    recipient, subject, attachmentName, messageId);
            return GatewayDispatchResult.builder()
                    .success(true)
                    .status(DeliveryStatus.SENT)
                    .providerMessageId(messageId)
                    .dispatchedAt(Instant.now())
                    .build();
        } catch (MailException | MessagingException | UnsupportedEncodingException ex) {
            log.warn("[LIVE_SMTP_EMAIL] Failed sending email to {}: {}", recipient, ex.getMessage(), ex);
            return failed(ex.getMessage());
        }
    }

    private String buildHtmlBody(String fromName, String subject, String plainBody) {
        String escapedBrand = HtmlUtils.htmlEscape(fromName);
        String escapedSubject = HtmlUtils.htmlEscape(subject);
        String escapedBody = HtmlUtils.htmlEscape(plainBody).replace("\r\n", "\n").replace("\n", "<br/>");
        return """
                <div style="font-family:Arial,Helvetica,sans-serif;background:#f8fafc;padding:24px;color:#0f172a;">
                  <div style="max-width:600px;margin:0 auto;background:#ffffff;border:1px solid #e2e8f0;border-radius:12px;overflow:hidden;">
                    <div style="background:#0f172a;color:#ffffff;padding:16px 24px;font-size:15px;font-weight:700;">
                      %s
                    </div>
                    <div style="padding:24px;">
                      <h2 style="margin:0 0 12px 0;font-size:18px;color:#0f172a;">%s</h2>
                      <div style="font-size:14px;line-height:1.6;color:#334155;">%s</div>
                    </div>
                    <div style="padding:12px 24px;background:#f8fafc;border-top:1px solid #e2e8f0;font-size:12px;color:#64748b;">
                      Sent via %s
                    </div>
                  </div>
                </div>
                """.formatted(escapedBrand, escapedSubject, escapedBody, escapedBrand);
    }

    private GatewayDispatchResult failed(String errorMessage) {
        return GatewayDispatchResult.builder()
                .success(false)
                .status(DeliveryStatus.FAILED)
                .errorMessage(StringUtils.hasText(errorMessage) ? errorMessage : "SMTP email dispatch failed")
                .dispatchedAt(Instant.now())
                .build();
    }
}
