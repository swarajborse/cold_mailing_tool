package com.founderreach.controller;

import com.founderreach.dto.ApiResponse;
import com.founderreach.dto.OutreachDtos;
import com.founderreach.outreach.OutreachAnalyticsService;
import com.founderreach.outreach.OutreachService;
import com.founderreach.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/outreach")
@RequiredArgsConstructor
@Tag(name = "Outreach Tracker", description = "Track outreach statuses, follow-ups, notes, and transparent analytics")
public class OutreachController {

    private final OutreachService outreachService;
    private final OutreachAnalyticsService analyticsService;

    @GetMapping
    @Operation(summary = "List user's outreach records")
    public ApiResponse<List<OutreachDtos.OutreachRecordResponse>> listOutreach() {
        return ApiResponse.ok(outreachService.listUserOutreach(SecurityUtils.currentUserId()));
    }

    @PostMapping
    @Operation(summary = "Create an outreach record (prevents duplicate records for the same founder)")
    public ApiResponse<OutreachDtos.OutreachRecordResponse> createOutreach(
            @Valid @RequestBody OutreachDtos.CreateOutreachRequest request
    ) {
        return ApiResponse.ok("Outreach record created",
                outreachService.createOutreach(SecurityUtils.currentUserId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update outreach status, notes, or next follow-up date")
    public ApiResponse<OutreachDtos.OutreachRecordResponse> updateOutreach(
            @PathVariable Long id,
            @Valid @RequestBody OutreachDtos.UpdateOutreachRequest request
    ) {
        return ApiResponse.ok("Outreach record updated",
                outreachService.updateOutreach(SecurityUtils.currentUserId(), id, request));
    }

    @GetMapping("/analytics")
    @Operation(summary = "Get user outreach funnel analytics and honest reporting indicators")
    public ApiResponse<OutreachDtos.OutreachAnalyticsResponse> getAnalytics() {
        return ApiResponse.ok(analyticsService.computeAnalytics(SecurityUtils.currentUserId()));
    }
}
