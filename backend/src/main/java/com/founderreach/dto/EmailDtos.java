package com.founderreach.dto;

import com.founderreach.entity.EmailDraftStatus;
import com.founderreach.entity.GenerationMode;
import com.founderreach.entity.OutreachPurpose;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class EmailDtos {

    private EmailDtos() {
    }

    public record GenerateEmailRequest(
            @NotNull(message = "Startup ID is required") Long startupId,
            @NotNull(message = "Founder ID is required") Long founderId,
            OutreachPurpose purpose,
            Boolean preferOllama,
            @Size(max = 500) String customFocusNote
    ) {
    }

    public record UpdateEmailDraftRequest(
            @NotBlank(message = "Subject is required")
            @Size(max = 300)
            String subject,

            @NotBlank(message = "Email body is required")
            @Size(max = 8000)
            String body,

            EmailDraftStatus status
    ) {
    }

    public record TestSendRequest(
            @Email(message = "Recipient must be a valid email address")
            String recipientEmail
    ) {
    }

    public record EmailDraftResponse(
            Long id,
            Long startupId,
            String startupName,
            String startupWebsite,
            String startupIndustry,
            Long founderId,
            String founderName,
            String founderRole,
            String founderContactEmail,
            String founderContactStatus,
            String subject,
            String body,
            int wordCount,
            GenerationMode generationMode,
            String modelName,
            boolean groundingVerified,
            String groundingNotes,
            List<String> personalizationSignals,
            EmailDraftStatus status,
            String lastTestRecipient,
            String lastTestDeliveryMode,
            Instant lastTestSentAt,
            List<StartupDtos.StartupSourceDto> sources,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record TestSendResponse(
            Long emailDraftId,
            String recipientEmail,
            String deliveryMode,
            boolean externalEmailDelivered,
            String message,
            Instant sentAt
    ) {
    }
}
