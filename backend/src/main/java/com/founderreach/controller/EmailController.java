package com.founderreach.controller;

import com.founderreach.dto.ApiResponse;
import com.founderreach.dto.EmailDtos;
import com.founderreach.email.EmailOrchestrationService;
import com.founderreach.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/emails")
@RequiredArgsConstructor
@Tag(name = "Cold Email Generator & Composer", description = "Personalized email generation, grounding validation, editing, and TEST_EMAIL-restricted test send")
public class EmailController {

    private final EmailOrchestrationService orchestrationService;

    @PostMapping("/generate")
    @Operation(summary = "Generate a personalized, grounded cold email draft for a founder")
    public ApiResponse<EmailDtos.EmailDraftResponse> generateEmail(
            @Valid @RequestBody EmailDtos.GenerateEmailRequest request
    ) {
        return ApiResponse.ok("Cold email generated",
                orchestrationService.generateAndSaveDraft(SecurityUtils.currentUserId(), request));
    }

    @GetMapping
    @Operation(summary = "List user's saved email drafts")
    public ApiResponse<List<EmailDtos.EmailDraftResponse>> listEmails() {
        return ApiResponse.ok(orchestrationService.listUserDrafts(SecurityUtils.currentUserId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a specific email draft")
    public ApiResponse<EmailDtos.EmailDraftResponse> getEmail(@PathVariable Long id) {
        return ApiResponse.ok(orchestrationService.getUserDraft(SecurityUtils.currentUserId(), id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edit and save an email draft")
    public ApiResponse<EmailDtos.EmailDraftResponse> updateEmail(
            @PathVariable Long id,
            @Valid @RequestBody EmailDtos.UpdateEmailDraftRequest request
    ) {
        return ApiResponse.ok("Draft saved",
                orchestrationService.updateUserDraft(SecurityUtils.currentUserId(), id, request));
    }

    @PostMapping("/{id}/test-send")
    @Operation(summary = "Send a test email strictly to the configured TEST_EMAIL (or simulated mode if SMTP is disabled)")
    public ApiResponse<EmailDtos.TestSendResponse> testSend(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) EmailDtos.TestSendRequest request
    ) {
        EmailDtos.TestSendResponse response =
                orchestrationService.testSendDraft(SecurityUtils.currentUserId(), id, request);
        return ApiResponse.ok(response.message(), response);
    }
}
