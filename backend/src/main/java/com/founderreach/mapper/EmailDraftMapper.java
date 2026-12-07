package com.founderreach.mapper;

import com.founderreach.dto.EmailDtos;
import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.EmailDraft;
import com.founderreach.entity.FounderEmail;
import com.founderreach.util.TextNormalizationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class EmailDraftMapper {

    private final FounderMapper founderMapper;

    public EmailDtos.EmailDraftResponse toResponse(EmailDraft draft) {
        FounderEmail contact = draft.getFounderEmail();
        if (contact == null) {
            contact = founderMapper.selectPrimaryEmail(draft.getFounder().getEmails());
        }

        String contactEmail = contact != null
                ? contact.getEmail()
                : TextNormalizationUtil.displayOrUnavailable(draft.getStartup().getPublicContactEmail());
        String contactStatus = contact != null
                ? contact.getVerificationStatus().name()
                : (draft.getStartup().getPublicContactEmail() != null ? "PUBLICLY_PUBLISHED" : "UNKNOWN");

        List<String> signals = (draft.getPersonalizationSignals() == null || draft.getPersonalizationSignals().isBlank())
                ? Collections.emptyList()
                : Arrays.stream(draft.getPersonalizationSignals().split("\\|\\|"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        List<StartupDtos.StartupSourceDto> sources = draft.getStartup().getSources().stream()
                .map(founderMapper::toSourceDto)
                .toList();

        return new EmailDtos.EmailDraftResponse(
                draft.getId(),
                draft.getStartup().getId(),
                draft.getStartup().getName(),
                draft.getStartup().getWebsite(),
                draft.getStartup().getIndustry(),
                draft.getFounder().getId(),
                draft.getFounder().getName(),
                TextNormalizationUtil.displayOrUnavailable(draft.getFounder().getRole()),
                contactEmail,
                contactStatus,
                draft.getSubject(),
                draft.getBody(),
                draft.getWordCount(),
                draft.getGenerationMode(),
                draft.getModelName(),
                Boolean.TRUE.equals(draft.getGroundingVerified()),
                draft.getGroundingNotes(),
                signals,
                draft.getStatus(),
                draft.getLastTestRecipient(),
                draft.getLastTestDeliveryMode(),
                draft.getLastTestSentAt(),
                sources,
                draft.getCreatedAt(),
                draft.getUpdatedAt()
        );
    }
}
