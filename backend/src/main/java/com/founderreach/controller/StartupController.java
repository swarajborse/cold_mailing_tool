package com.founderreach.controller;

import com.founderreach.discovery.CsvStartupImportService;
import com.founderreach.dto.ApiResponse;
import com.founderreach.dto.PageResponse;
import com.founderreach.dto.StartupDtos;
import com.founderreach.security.SecurityUtils;
import com.founderreach.service.StartupQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/startups")
@RequiredArgsConstructor
@Tag(name = "Startups", description = "Indian startup discovery, filtering, matching scores, and CSV import")
public class StartupController {

    private final StartupQueryService startupQueryService;
    private final CsvStartupImportService csvImportService;

    @GetMapping
    @Operation(summary = "List startups with pagination, filtering, and optional relevance sorting")
    public ApiResponse<PageResponse<StartupDtos.StartupSummaryDto>> listStartups(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String industry,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String stage,
            @RequestParam(required = false) String companySize,
            @RequestParam(required = false) Boolean hasCareersPage,
            @RequestParam(defaultValue = "relevance") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        Long userId = SecurityUtils.optionalUserId().orElse(null);
        return ApiResponse.ok(startupQueryService.listStartups(
                userId, query, industry, location, stage, companySize, hasCareersPage, sortBy, page, size
        ));
    }

    @GetMapping("/search")
    @Operation(summary = "Search and filter startups")
    public ApiResponse<PageResponse<StartupDtos.StartupSummaryDto>> searchStartups(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String industry,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String stage,
            @RequestParam(required = false) String companySize,
            @RequestParam(required = false) Boolean hasCareersPage,
            @RequestParam(defaultValue = "relevance") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        Long userId = SecurityUtils.optionalUserId().orElse(null);
        return ApiResponse.ok(startupQueryService.listStartups(
                userId, q, industry, location, stage, companySize, hasCareersPage, sortBy, page, size
        ));
    }

    @GetMapping("/recommended")
    @Operation(summary = "Get top startups ranked by explainable match score for the authenticated user")
    public ApiResponse<List<StartupDtos.StartupSummaryDto>> getRecommended(
            @RequestParam(defaultValue = "6") int limit
    ) {
        return ApiResponse.ok(startupQueryService.getRecommendedStartups(SecurityUtils.currentUserId(), limit));
    }

    @GetMapping("/filters")
    @Operation(summary = "Get available filter values for industries, locations, stages, and company sizes")
    public ApiResponse<StartupDtos.StartupFilterMetadataDto> getFilterMetadata() {
        return ApiResponse.ok(startupQueryService.getFilterMetadata());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get full details, founders, sources, and match breakdown for a startup")
    public ApiResponse<StartupDtos.StartupDetailDto> getStartupById(@PathVariable Long id) {
        Long userId = SecurityUtils.optionalUserId().orElse(null);
        return ApiResponse.ok(startupQueryService.getStartupById(id, userId));
    }

    @PostMapping(value = "/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Expand the startup database by importing a verified CSV file")
    public ApiResponse<StartupDtos.CsvImportResultDto> importCsv(
            @RequestPart("file") MultipartFile file
    ) {
        return ApiResponse.ok("CSV import completed", csvImportService.importCsv(file));
    }
}
