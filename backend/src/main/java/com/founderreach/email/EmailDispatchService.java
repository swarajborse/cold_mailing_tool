package com.founderreach.email;

import com.founderreach.config.AppProperties;
import com.founderreach.dto.EmailDtos;
import com.founderreach.entity.EmailDraft;
import com.founderreach.entity.EmailDraftStatus;
import com.founderreach.entity.OutreachRecord;
import com.founderreach.entity.OutreachStatus;
import com.founderreach.exception.SafetyGuardException;
import com.founderreach.repository.EmailDraftRepository;
import com.founderreach.repository.FounderEmailRepository;
import com.founderreach.repository.OutreachRecordRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EmailDispatchService {

    private static final Logger log = LoggerFactory.getLogger(EmailDispatchService.class);

    private final AppProperties properties;
    private final EmailDraftRepository emailDraftRepository;
    private final FounderEmailRepository founderEmailRepository;
    private final OutreachRecordRepository outreachRecordRepository;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Transactional
    public EmailDtos.TestSendResponse sendTestEmail(EmailDraft draft, String requestedRecipient) {
        String configuredTestEmail = properties.getSafety().getTestEmail();
        if (configuredTestEmail == null || configuredTestEmail.isBlank() || !configuredTestEmail.contains("@")) {
            throw new SafetyGuardException(
                    "Safety guard blocked test send: TEST_EMAIL environment variable is not configured."
            );
        }

        String normalizedConfigured = configuredTestEmail.trim().toLowerCase(Locale.ROOT);
        String targetRecipient = (requestedRecipient == null || requestedRecipient.isBlank())
                ? normalizedConfigured
                : requestedRecipient.trim().toLowerCase(Locale.ROOT);

        // CRITICAL SAFETY REQUIREMENT: Outgoing email MUST ONLY match configured TEST_EMAIL.
        if (!targetRecipient.equals(normalizedConfigured)) {
            throw new SafetyGuardException(
                    "Safety guard blocked send: outgoing test emails are strictly restricted to TEST_EMAIL ("
                            + configuredTestEmail + "). Real founder email addresses cannot be emailed."
            );
        }

        // Extra defense-in-depth check: never allow sending to any stored founder contact unless it literally equals TEST_EMAIL
        if (founderEmailRepository.existsByEmailIgnoreCase(targetRecipient)
                && !targetRecipient.equals(normalizedConfigured)) {
            throw new SafetyGuardException("Safety guard blocked send to a stored founder contact email.");
        }

        Instant sentAt = Instant.now();
        String deliveryMode;
        boolean externalDelivered;
        String message;

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (properties.getSafety().isSmtpEnabled() && mailSender != null) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(properties.getSafety().getSmtpFrom());
                msg.setTo(targetRecipient);
                msg.setSubject("[FounderReach Test Send] " + draft.getSubject());
                msg.setText(draft.getBody()
                        + "\n\n---\n[TEST SEND NOTICE] Target Founder: " + draft.getFounder().getName()
                        + " (" + draft.getStartup().getName() + "). Delivered safely to TEST_EMAIL only.");
                mailSender.send(msg);
                deliveryMode = "SMTP_DELIVERED";
                externalDelivered = true;
                message = "Test email delivered via SMTP strictly to configured TEST_EMAIL (" + targetRecipient + "). No founder was contacted.";
            } catch (Exception ex) {
                log.warn("SMTP test-send failed, falling back to simulated audit mode: {}", ex.getMessage());
                deliveryMode = "SIMULATED_NO_SMTP";
                externalDelivered = false;
                message = "SMTP delivery unavailable (" + ex.getMessage() + "). Recorded as SIMULATED test send only — NO external email was delivered.";
            }
        } else {
            deliveryMode = "SIMULATED_NO_SMTP";
            externalDelivered = false;
            message = "Simulated test send recorded for " + targetRecipient
                    + " (SMTP_ENABLED=false). No external email was delivered and no real founder was contacted.";
        }

        draft.setStatus(EmailDraftStatus.TEST_SENT);
        draft.setLastTestRecipient(targetRecipient);
        draft.setLastTestDeliveryMode(deliveryMode);
        draft.setLastTestSentAt(sentAt);
        emailDraftRepository.save(draft);

        // Sync or create corresponding OutreachRecord cleanly (preventing duplicates per user + founder)
        OutreachRecord outreach = outreachRecordRepository
                .findByUserIdAndFounderId(draft.getUser().getId(), draft.getFounder().getId())
                .orElseGet(() -> {
                    OutreachRecord rec = new OutreachRecord();
                    rec.setUser(draft.getUser());
                    rec.setStartup(draft.getStartup());
                    rec.setFounder(draft.getFounder());
                    return rec;
                });
        outreach.setEmailDraft(draft);
        outreach.setEmailSubject(draft.getSubject());
        outreach.setStatus(OutreachStatus.TEST_SENT);
        outreach.setIsSimulated(!externalDelivered);
        outreach.setSentAt(sentAt);
        outreachRecordRepository.save(outreach);

        return new EmailDtos.TestSendResponse(
                draft.getId(),
                targetRecipient,
                deliveryMode,
                externalDelivered,
                message,
                sentAt
        );
    }
}
