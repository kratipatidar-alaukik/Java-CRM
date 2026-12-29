package com.crm.backend.integration.email;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Primary password reset email sender that uses SMTP when configured and falls back cleanly
 * to console logging when running without live mail credentials.
 */
@Slf4j
@Primary
@Service
@RequiredArgsConstructor
public class SmtpPasswordResetEmailService implements PasswordResetEmailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final CommunicationProperties properties;
    private final DevPasswordResetEmailService devFallback;

    @Value("${spring.mail.host:}")
    private String smtpHost;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @Value("${spring.mail.password:}")
    private String smtpPassword;

    @Async
    @Override
    public void sendPasswordResetEmail(String toEmail, String fullName, String resetLink, long expiryMinutes) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || !properties.isEmailLiveReady(smtpHost, smtpUsername, smtpPassword)) {
            devFallback.sendPasswordResetEmail(toEmail, fullName, resetLink, expiryMinutes);
            return;
        }

        String fromAddress = properties.resolveFromEmail(smtpUsername);
        String fromName = properties.resolveFromName();
        String safeName = StringUtils.hasText(fullName) ? fullName.trim() : "User";
        String resetCode = resolveResetCode(resetLink);
        boolean includeExternalLink = StringUtils.hasText(resetLink) && !isLocalUrl(resetLink);

        String plainBody = includeExternalLink
                ? """
                        Hello %s,

                        We received a request to reset your %s account password.

                        Open this link within %d minutes to choose a new password:
                        %s

                        Reset code: %s

                        If you did not request this change, you can ignore this message.
                        """.formatted(safeName, fromName, expiryMinutes, resetLink, resetCode)
                : """
                        Hello %s,

                        We received a request to reset your %s account password.

                        Enter the verification code below on the Reset Password screen (valid for %d minutes):

                        %s

                        If you did not request this change, you can ignore this message.
                        """.formatted(safeName, fromName, expiryMinutes, resetCode);

        String htmlLinkSection = includeExternalLink
                ? "<p style=\"margin:0 0 14px 0;font-size:14px;word-break:break-all;\"><a href=\""
                        + HtmlUtils.htmlEscape(resetLink) + "\" style=\"color:#2563eb;\">"
                        + HtmlUtils.htmlEscape(resetLink) + "</a></p>"
                : "";

        String htmlBody = """
                <div style="font-family:Arial,Helvetica,sans-serif;padding:20px;color:#0f172a;line-height:1.6;">
                  <p style="margin:0 0 12px 0;font-size:14px;">Hello %s,</p>
                  <p style="margin:0 0 14px 0;font-size:14px;">
                    We received a request to reset your %s account password. Enter this verification code on the Reset Password screen within <strong>%d minutes</strong>:
                  </p>
                  %s
                  <div style="margin:14px 0;padding:12px 16px;background:#f8fafc;border:1px solid #cbd5e1;border-radius:8px;display:inline-block;">
                    <span style="font-family:Consolas,Monaco,monospace;font-size:18px;font-weight:700;letter-spacing:1px;color:#0f172a;">%s</span>
                  </div>
                  <p style="margin:16px 0 0 0;font-size:12px;color:#64748b;">
                    If you did not request this change, you can ignore this message.
                  </p>
                </div>
                """.formatted(
                HtmlUtils.htmlEscape(safeName),
                HtmlUtils.htmlEscape(fromName),
                expiryMinutes,
                htmlLinkSection,
                HtmlUtils.htmlEscape(resetCode)
        );

        try {
            long startNs = System.nanoTime();
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            mimeMessage.setFrom(new InternetAddress(fromAddress, fromName, StandardCharsets.UTF_8.name()));
            String replyTo = properties.getEmail() != null ? properties.getEmail().getReplyTo() : null;
            if (StringUtils.hasText(replyTo) && !replyTo.trim().startsWith("YOUR_")) {
                mimeMessage.setReplyTo(InternetAddress.parse(replyTo.trim()));
            } else {
                mimeMessage.setReplyTo(new InternetAddress[]{
                        new InternetAddress(fromAddress, fromName, StandardCharsets.UTF_8.name())
                });
            }
            mimeMessage.setSentDate(new Date());
            mimeMessage.setRecipients(jakarta.mail.Message.RecipientType.TO, InternetAddress.parse(toEmail.trim()));
            mimeMessage.setSubject(fromName + " - Password Reset Request", StandardCharsets.UTF_8.name());

            MimeBodyPart plainPart = new MimeBodyPart();
            plainPart.setText(plainBody, StandardCharsets.UTF_8.name(), "plain");

            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setText(htmlBody, StandardCharsets.UTF_8.name(), "html");

            MimeMultipart alternative = new MimeMultipart("alternative");
            alternative.addBodyPart(plainPart);
            alternative.addBodyPart(htmlPart);
            mimeMessage.setContent(alternative);

            mailSender.send(mimeMessage);
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
            log.info("[LIVE_SMTP_EMAIL] Sent password reset email to {} in {} ms (messageId={})",
                    toEmail, elapsedMs, mimeMessage.getMessageID());
        } catch (MailException | MessagingException | UnsupportedEncodingException ex) {
            log.error("[LIVE_SMTP_EMAIL] Failed sending password reset email to {}: {}", toEmail, ex.getMessage(), ex);
        }
    }

    private String resolveResetCode(String resetLink) {
        if (!StringUtils.hasText(resetLink)) {
            return "";
        }
        int idx = resetLink.indexOf("token=");
        if (idx < 0) {
            return resetLink.trim();
        }
        String token = resetLink.substring(idx + 6);
        int amp = token.indexOf('&');
        return (amp >= 0 ? token.substring(0, amp) : token).trim();
    }

    private boolean isLocalUrl(String url) {
        String lower = url.toLowerCase();
        return lower.contains("://localhost") || lower.contains("://127.0.0.1");
    }
}
