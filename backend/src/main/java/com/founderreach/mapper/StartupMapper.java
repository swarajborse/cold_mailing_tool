package com.founderreach.mapper;

import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.Startup;
import com.founderreach.util.TextNormalizationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class StartupMapper {

    private final FounderMapper founderMapper;

    public StartupDtos.StartupSummaryDto toSummaryDto(Startup startup, StartupDtos.MatchBreakdownDto match) {
        List<StartupDtos.StartupSourceDto> sources = startup.getSources().stream()
                .map(founderMapper::toSourceDto)
                .toList();

        return new StartupDtos.StartupSummaryDto(
                startup.getId(),
                startup.getName(),
                startup.getSlug(),
                startup.getDescription(),
                startup.getWebsite(),
                startup.getDomain(),
                startup.getIndustry(),
                startup.getLocation(),
                TextNormalizationUtil.displayOrUnavailable(startup.getStage()),
                TextNormalizationUtil.displayOrUnavailable(startup.getCompanySize()),
                startup.getCareersPage(),
                startup.getLinkedinUrl(),
                TextNormalizationUtil.displayOrUnavailable(startup.getFundingInfo()),
                startup.getPublicContactEmail(),
                startup.getLastVerifiedDate(),
                startup.getFounders().stream().map(founderMapper::toSummaryDto).toList(),
                sources,
                match
        );
    }

    public StartupDtos.StartupDetailDto toDetailDto(Startup startup, StartupDtos.MatchBreakdownDto match) {
        List<StartupDtos.StartupSourceDto> sources = startup.getSources().stream()
                .map(founderMapper::toSourceDto)
                .toList();

        return new StartupDtos.StartupDetailDto(
                startup.getId(),
                startup.getName(),
                startup.getSlug(),
                startup.getDescription(),
                startup.getWebsite(),
                startup.getDomain(),
                startup.getIndustry(),
                startup.getLocation(),
                TextNormalizationUtil.displayOrUnavailable(startup.getStage()),
                TextNormalizationUtil.displayOrUnavailable(startup.getCompanySize()),
                startup.getCareersPage(),
                startup.getLinkedinUrl(),
                TextNormalizationUtil.displayOrUnavailable(startup.getFundingInfo()),
                startup.getPublicContactEmail(),
                startup.getLastVerifiedDate(),
                startup.getFounders().stream()
                        .map(founder -> founderMapper.toDetailDto(founder, sources))
                        .toList(),
                sources,
                match
        );
    }
}
