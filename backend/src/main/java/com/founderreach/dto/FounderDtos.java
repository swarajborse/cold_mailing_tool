package com.founderreach.dto;

import com.founderreach.entity.ConfidenceLevel;
import com.founderreach.entity.DiscoveryMethod;
import com.founderreach.entity.EmailContactType;
import com.founderreach.entity.VerificationStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class FounderDtos {

    private FounderDtos() {
    }

    public record FounderEmailDto(
            Long id,
            String email,
            EmailContactType contactType,
            String sourceUrl,
            DiscoveryMethod discoveryMethod,
            VerificationStatus verificationStatus,
            ConfidenceLevel confidenceLevel,
            String mxRecords,
            String notes,
            Instant lastCheckedAt
    ) {
    }

    public record FounderSummaryDto(
            Long id,
            String name,
            String role,
            String publicProfileUrl,
            String primaryEmailDisplay,
            VerificationStatus primaryEmailStatus
    ) {
    }

    public record FounderDto(
            Long id,
            Long startupId,
            String startupName,
            String startupWebsite,
            String startupDomain,
            String startupIndustry,
            String startupLocation,
            String name,
            String role,
            String background,
            String publicProfileUrl,
            String sourceUrl,
            LocalDate lastVerifiedDate,
            List<FounderEmailDto> emails,
            List<StartupDtos.StartupSourceDto> startupSources
    ) {
    }

    public record CreateFounderEmailRequest(
            @NotBlank(message = "Email address is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 255)
            String email,

            @NotNull(message = "Contact type is required")
            EmailContactType contactType,

            @Size(max = 600)
            String sourceUrl,

            @NotNull(message = "Discovery method is required")
            DiscoveryMethod discoveryMethod,

            @NotNull(message = "Verification status is required")
            VerificationStatus verificationStatus,

            @Size(max = 1000)
            String notes,

            boolean runMxCheck
    ) {
    }

    public record UpdateFounderEmailRequest(
            @NotBlank(message = "Email address is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 255)
            String email,

            @NotNull(message = "Verification status is required")
            VerificationStatus verificationStatus,

            @Size(max = 600)
            String sourceUrl,

            @Size(max = 1000)
            String notes,

            boolean runMxCheck
    ) {
    }

    public record DomainVerificationResponse(
            String domain,
            boolean domainResolved,
            boolean mxFound,
            List<String> mxRecords,
            VerificationStatus resultingStatus,
            List<String> unverifiedPatternCandidates,
            String disclaimer,
            Instant checkedAt
    ) {
    }
}
