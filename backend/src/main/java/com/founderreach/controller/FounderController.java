package com.founderreach.controller;

import com.founderreach.discovery.FounderEmailDiscoveryService;
import com.founderreach.dto.ApiResponse;
import com.founderreach.dto.FounderDtos;
import com.founderreach.service.FounderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Founders & Email Verification", description = "Founder profiles, DNS/MX domain checks, and manual contact verification")
public class FounderController {

    private final FounderService founderService;
    private final FounderEmailDiscoveryService emailDiscoveryService;

    @GetMapping("/founders/{id}")
    @Operation(summary = "Get detailed founder profile, verification states, and source provenance")
    public ApiResponse<FounderDtos.FounderDto> getFounder(@PathVariable Long id) {
        return ApiResponse.ok(founderService.getFounderById(id));
    }

    @GetMapping("/startups/{id}/founders")
    @Operation(summary = "List founders for a startup")
    public ApiResponse<List<FounderDtos.FounderDto>> getFoundersByStartup(@PathVariable Long id) {
        return ApiResponse.ok(founderService.getFoundersByStartup(id));
    }

    @PostMapping("/founders/{id}/verify-domain")
    @Operation(summary = "Run real DNS/MX domain verification and display transparent pattern disclaimers")
    public ApiResponse<FounderDtos.DomainVerificationResponse> verifyDomain(@PathVariable Long id) {
        return ApiResponse.ok(emailDiscoveryService.verifyFounderDomain(id));
    }

    @PostMapping("/founders/{id}/emails")
    @Operation(summary = "Add or verify a founder/company contact email with provenance")
    public ApiResponse<FounderDtos.FounderEmailDto> addFounderEmail(
            @PathVariable Long id,
            @Valid @RequestBody FounderDtos.CreateFounderEmailRequest request
    ) {
        return ApiResponse.ok("Contact email saved", emailDiscoveryService.addFounderEmail(id, request));
    }

    @PutMapping("/founders/emails/{emailId}")
    @Operation(summary = "Manually correct or update a founder email verification record")
    public ApiResponse<FounderDtos.FounderEmailDto> updateFounderEmail(
            @PathVariable Long emailId,
            @Valid @RequestBody FounderDtos.UpdateFounderEmailRequest request
    ) {
        return ApiResponse.ok("Contact email updated", emailDiscoveryService.updateFounderEmail(emailId, request));
    }
}
