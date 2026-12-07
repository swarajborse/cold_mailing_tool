package com.founderreach.mapper;

import com.founderreach.dto.OutreachDtos;
import com.founderreach.entity.OutreachRecord;
import com.founderreach.util.TextNormalizationUtil;
import org.springframework.stereotype.Component;

@Component
public class OutreachMapper {

    public OutreachDtos.OutreachRecordResponse toResponse(OutreachRecord record) {
        return new OutreachDtos.OutreachRecordResponse(
                record.getId(),
                record.getStartup().getId(),
                record.getStartup().getName(),
                record.getStartup().getIndustry(),
                record.getFounder().getId(),
                record.getFounder().getName(),
                TextNormalizationUtil.displayOrUnavailable(record.getFounder().getRole()),
                record.getEmailDraft() != null ? record.getEmailDraft().getId() : null,
                record.getEmailSubject(),
                record.getStatus(),
                record.getNotes(),
                Boolean.TRUE.equals(record.getIsSimulated()),
                record.getSentAt(),
                record.getNextFollowUpDate(),
                record.getCreatedAt(),
                record.getUpdatedAt()
        );
    }
}
