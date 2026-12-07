package com.founderreach.mapper;

import com.founderreach.dto.FounderDtos;
import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.Founder;
import com.founderreach.entity.FounderEmail;
import com.founderreach.entity.StartupSource;
import com.founderreach.entity.VerificationStatus;
import com.founderreach.util.TextNormalizationUtil;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class FounderMapper {

    public FounderDtos.FounderEmailDto toEmailDto(FounderEmail email) {
        return new FounderDtos.FounderEmailDto(
                email.getId(),
                email.getEmail(),
                email.getContactType(),
                email.getSourceUrl(),
                email.getDiscoveryMethod(),
                email.getVerificationStatus(),
                email.getConfidenceLevel(),
                email.getMxRecords(),
                email.getNotes(),
                email.getLastCheckedAt()
        );
    }

    public FounderDtos.FounderSummaryDto toSummaryDto(Founder founder) {
        FounderEmail bestEmail = selectPrimaryEmail(founder.getEmails());
        String emailDisplay = bestEmail != null ? bestEmail.getEmail() : "Not publicly available";
        VerificationStatus status = bestEmail != null ? bestEmail.getVerificationStatus() : VerificationStatus.UNKNOWN;

        return new FounderDtos.FounderSummaryDto(
                founder.getId(),
                founder.getName(),
                TextNormalizationUtil.displayOrUnavailable(founder.getRole()),
                founder.getPublicProfileUrl(),
                emailDisplay,
                status
        );
    }

    public FounderDtos.FounderDto toDetailDto(Founder founder, List<StartupDtos.StartupSourceDto> startupSources) {
        return new FounderDtos.FounderDto(
                founder.getId(),
                founder.getStartup().getId(),
                founder.getStartup().getName(),
                founder.getStartup().getWebsite(),
                founder.getStartup().getDomain(),
                founder.getStartup().getIndustry(),
                founder.getStartup().getLocation(),
                founder.getName(),
                TextNormalizationUtil.displayOrUnavailable(founder.getRole()),
                TextNormalizationUtil.displayOrUnavailable(founder.getBackground()),
                founder.getPublicProfileUrl(),
                founder.getSourceUrl(),
                founder.getLastVerifiedDate(),
                founder.getEmails().stream().map(this::toEmailDto).toList(),
                startupSources
        );
    }

    public StartupDtos.StartupSourceDto toSourceDto(StartupSource source) {
        return new StartupDtos.StartupSourceDto(
                source.getId(),
                source.getSourceName(),
                source.getSourceUrl(),
                source.getSourceType(),
                source.getVerifiedAt()
        );
    }

    public FounderEmail selectPrimaryEmail(List<FounderEmail> emails) {
        if (emails == null || emails.isEmpty()) {
            return null;
        }
        return emails.stream()
                .min(Comparator.comparingInt(e -> rankStatus(e.getVerificationStatus())))
                .orElse(null);
    }

    private int rankStatus(VerificationStatus status) {
        if (status == null) {
            return 99;
        }
        return switch (status) {
            case PUBLICLY_PUBLISHED -> 0;
            case MX_VALID -> 1;
            case DOMAIN_VALID -> 2;
            case INFERRED_UNVERIFIED -> 3;
            case UNKNOWN -> 4;
        };
    }
}
