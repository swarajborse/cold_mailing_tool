package com.founderreach.dto;

import com.founderreach.entity.OutreachStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

public final class OutreachDtos {

    private OutreachDtos() {
    }

    public record CreateOutreachRequest(
            @NotNull(message = "Startup ID is required") Long startupId,
            @NotNull(message = "Founder ID is required") Long founderId,
            Long emailDraftId,
            @NotBlank(message = "Email subject is required") @Size(max = 300) String emailSubject,
            OutreachStatus status,
            @Size(max = 2000) String notes,
            LocalDate nextFollowUpDate
    ) {
    }

    public record UpdateOutreachRequest(
            @NotNull(message = "Status is required") OutreachStatus status,
            @Size(max = 2000) String notes,
            LocalDate nextFollowUpDate
    ) {
    }

    public record OutreachRecordResponse(
            Long id,
            Long startupId,
            String startupName,
            String startupIndustry,
            Long founderId,
            String founderName,
            String founderRole,
            Long emailDraftId,
            String emailSubject,
            OutreachStatus status,
            String notes,
            boolean isSimulated,
            Instant sentAt,
            LocalDate nextFollowUpDate,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record OutreachAnalyticsResponse(
            long totalCompaniesDiscovered,
            long totalRelevantMatches,
            long emailsGenerated,
            long draftsSaved,
            long testEmailsSent,
            long followUpsScheduled,
            long responsesRecorded,
            Map<String, Long> statusBreakdown,
            String honestyNotice
    ) {
    }
}
