package com.founderreach.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class StartupDtos {

    private StartupDtos() {
    }

    public record StartupSourceDto(
            Long id,
            String sourceName,
            String sourceUrl,
            String sourceType,
            LocalDate verifiedAt
    ) {
    }

    public record MatchBreakdownDto(
            int overallScore,
            int skillScore,
            int industryScore,
            int careerInterestScore,
            int experienceScore,
            int locationScore,
            Map<String, Double> weights,
            List<String> matchedSkills,
            List<String> matchedIndustries,
            List<String> matchedLocations,
            boolean targetCompanyMatch,
            String explanation,
            String factualBasisNotice
    ) {
    }

    public record StartupSummaryDto(
            Long id,
            String name,
            String slug,
            String description,
            String website,
            String domain,
            String industry,
            String location,
            String stage,
            String companySize,
            String careersPage,
            String linkedinUrl,
            String fundingInfo,
            String publicContactEmail,
            LocalDate lastVerifiedDate,
            List<FounderDtos.FounderSummaryDto> founders,
            List<StartupSourceDto> sources,
            MatchBreakdownDto match
    ) {
    }

    public record StartupDetailDto(
            Long id,
            String name,
            String slug,
            String description,
            String website,
            String domain,
            String industry,
            String location,
            String stage,
            String companySize,
            String careersPage,
            String linkedinUrl,
            String fundingInfo,
            String publicContactEmail,
            LocalDate lastVerifiedDate,
            List<FounderDtos.FounderDto> founders,
            List<StartupSourceDto> sources,
            MatchBreakdownDto match
    ) {
    }

    public record StartupFilterMetadataDto(
            List<String> industries,
            List<String> locations,
            List<String> stages,
            List<String> companySizes
    ) {
    }

    public record CsvImportResultDto(
            int totalRowsProcessed,
            int startupsCreated,
            int startupsUpdated,
            int foundersCreated,
            List<String> warnings
    ) {
    }
}
