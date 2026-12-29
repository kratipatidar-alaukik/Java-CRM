package com.crm.backend.integration.email;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * Dispatches meeting invitation, update, and cancellation emails to invited recipients via SMTP
 * after the meeting transaction commits.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MeetingInvitationEmailService {

    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("EEE, MMM d, yyyy 'at' hh:mm a z");

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final CommunicationProperties properties;

    @Value("${spring.mail.host:}")
    private String smtpHost;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @Value("${spring.mail.password:}")
    private String smtpPassword;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onMeetingInvitation(MeetingInvitationEvent event) {
        if (event == null || event.recipients() == null || event.recipients().isEmpty()) {
            return;
        }
        dispatchInvites(event);
    }

    public void dispatchInvites(MeetingInvitationEvent event) {
        if (event == null || event.recipients() == null || event.recipients().isEmpty()) {
            return;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || !properties.isEmailLiveReady(smtpHost, smtpUsername, smtpPassword)) {
            log.info("[DEV_MEETING_EMAIL] SMTP not live; would send '{}' invite for meeting '{}' to {} recipient(s)",
                    event.actionLabel(), event.title(), event.recipients().size());
            return;
        }

        String fromAddress = properties.resolveFromEmail(smtpUsername);
        String fromName = properties.resolveFromName();
        String subject = fromName + " - Meeting " + event.actionLabel() + ": " + event.title();

        String startText = event.startTime() != null
                ? DISPLAY_FMT.format(event.startTime().atZone(ZoneId.systemDefault()))
                : "TBD";
        String endText = event.endTime() != null
                ? DISPLAY_FMT.format(event.endTime().atZone(ZoneId.systemDefault()))
                : "TBD";
        String whereText = StringUtils.hasText(event.meetingLink())
                ? event.meetingLink().trim()
                : (StringUtils.hasText(event.location()) ? event.location().trim() : "Details to follow");

        for (MeetingInvitationEvent.InviteRecipient recipient : event.recipients()) {
            if (!StringUtils.hasText(recipient.email())) {
                continue;
            }
            sendSingleInvite(mailSender, fromAddress, fromName, subject, startText, endText, whereText, event, recipient);
        }
    }

    private void sendSingleInvite(
            JavaMailSender mailSender,
            String fromAddress,
            String fromName,
            String subject,
            String startText,
            String endText,
            String whereText,
            MeetingInvitationEvent event,
            MeetingInvitationEvent.InviteRecipient recipient
    ) {
        String safeRecipient = StringUtils.hasText(recipient.name()) ? recipient.name().trim() : "Guest";
        String organizer = StringUtils.hasText(event.organizerName()) ? event.organizerName().trim() : fromName;

        StringBuilder plain = new StringBuilder();
        plain.append("Hello ").append(safeRecipient).append(",\n\n");
        plain.append("Your meeting \"").append(event.title()).append("\" has been ")
                .append(event.actionLabel().toLowerCase()).append(".\n\n");
        plain.append("Organizer: ").append(organizer).append("\n");
        plain.append("Format: ").append(event.meetingType()).append("\n");
        plain.append("Starts: ").append(startText).append("\n");
        plain.append("Ends: ").append(endText).append("\n");
        plain.append("Location / Link: ").append(whereText).append("\n");
        if (StringUtils.hasText(event.agenda())) {
            plain.append("Agenda: ").append(event.agenda().trim()).append("\n");
        }
        if (StringUtils.hasText(event.description())) {
            plain.append("Notes: ").append(event.description().trim()).append("\n");
        }
        plain.append("\nSent via ").append(fromName).append("\n");

        String agendaHtml = StringUtils.hasText(event.agenda())
                ? "<p style=\"margin:8px 0 0 0;font-size:13px;color:#334155;\"><strong>Agenda:</strong> "
                        + HtmlUtils.htmlEscape(event.agenda().trim()) + "</p>"
                : "";
        String descHtml = StringUtils.hasText(event.description())
                ? "<p style=\"margin:8px 0 0 0;font-size:13px;color:#334155;\"><strong>Details:</strong> "
                        + HtmlUtils.htmlEscape(event.description().trim()) + "</p>"
                : "";

        String html = """
                <div style="font-family:Arial,Helvetica,sans-serif;padding:20px;color:#0f172a;line-height:1.6;">
                  <p style="margin:0 0 12px 0;font-size:14px;">Hello %s,</p>
                  <p style="margin:0 0 14px 0;font-size:14px;">
                    Meeting <strong>%s</strong> has been <strong>%s</strong>.
                  </p>
                  <div style="padding:14px 16px;background:#f8fafc;border:1px solid #cbd5e1;border-radius:8px;font-size:13px;">
                    <p style="margin:0 0 6px 0;"><strong>Organizer:</strong> %s</p>
                    <p style="margin:0 0 6px 0;"><strong>Format:</strong> %s</p>
                    <p style="margin:0 0 6px 0;"><strong>Starts:</strong> %s</p>
                    <p style="margin:0 0 6px 0;"><strong>Ends:</strong> %s</p>
                    <p style="margin:0;"><strong>Location / Link:</strong> %s</p>
                    %s
                    %s
                  </div>
                  <p style="margin:16px 0 0 0;font-size:12px;color:#64748b;">Sent via %s</p>
                </div>
                """.formatted(
                HtmlUtils.htmlEscape(safeRecipient),
                HtmlUtils.htmlEscape(event.title()),
                HtmlUtils.htmlEscape(event.actionLabel().toLowerCase()),
                HtmlUtils.htmlEscape(organizer),
                HtmlUtils.htmlEscape(String.valueOf(event.meetingType())),
                HtmlUtils.htmlEscape(startText),
                HtmlUtils.htmlEscape(endText),
                HtmlUtils.htmlEscape(whereText),
                agendaHtml,
                descHtml,
                HtmlUtils.htmlEscape(fromName)
        );

        try {
            long startNs = System.nanoTime();
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            mimeMessage.setFrom(new InternetAddress(fromAddress, fromName, StandardCharsets.UTF_8.name()));
            if (StringUtils.hasText(event.organizerEmail())) {
                mimeMessage.setReplyTo(new InternetAddress[]{
                        new InternetAddress(event.organizerEmail().trim(), organizer, StandardCharsets.UTF_8.name())
                });
            } else {
                mimeMessage.setReplyTo(new InternetAddress[]{
                        new InternetAddress(fromAddress, fromName, StandardCharsets.UTF_8.name())
                });
            }
            mimeMessage.setSentDate(new Date());
            mimeMessage.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient.email().trim()));
            mimeMessage.setSubject(subject, StandardCharsets.UTF_8.name());

            MimeBodyPart plainPart = new MimeBodyPart();
            plainPart.setText(plain.toString(), StandardCharsets.UTF_8.name(), "plain");

            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setText(html, StandardCharsets.UTF_8.name(), "html");

            MimeMultipart alternative = new MimeMultipart("alternative");
            alternative.addBodyPart(plainPart);
            alternative.addBodyPart(htmlPart);
            mimeMessage.setContent(alternative);

            mailSender.send(mimeMessage);
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
            log.info("[LIVE_SMTP_EMAIL] Sent meeting '{}' email to {} in {} ms",
                    event.actionLabel(), recipient.email(), elapsedMs);
        } catch (MailException | MessagingException | UnsupportedEncodingException ex) {
            log.error("[LIVE_SMTP_EMAIL] Failed sending meeting '{}' email to {}: {}",
                    event.actionLabel(), recipient.email(), ex.getMessage(), ex);
        }
    }
}
