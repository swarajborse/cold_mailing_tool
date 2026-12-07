package com.founderreach.controller;

import com.founderreach.dto.ApiResponse;
import com.founderreach.dto.ProfileDtos;
import com.founderreach.security.SecurityUtils;
import com.founderreach.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@Tag(name = "Profile & Resume", description = "User profile management and transparent PDF/DOCX resume extraction")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    @Operation(summary = "Get current user's structured profile and completeness score")
    public ApiResponse<ProfileDtos.ProfileResponse> getProfile() {
        return ApiResponse.ok(profileService.getOrCreateProfile(SecurityUtils.currentUserId()));
    }

    @PutMapping
    @Operation(summary = "Update user profile after reviewing extracted or manually entered data")
    public ApiResponse<ProfileDtos.ProfileResponse> updateProfile(
            @Valid @RequestBody ProfileDtos.UpdateProfileRequest request
    ) {
        return ApiResponse.ok("Profile saved successfully",
                profileService.updateProfile(SecurityUtils.currentUserId(), request));
    }

    @PostMapping(value = "/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload and parse a PDF or DOCX resume without inventing missing fields")
    public ApiResponse<ProfileDtos.ResumeExtractionResponse> uploadResume(
            @RequestPart("file") MultipartFile file
    ) {
        return ApiResponse.ok("Resume parsed for user review",
                profileService.processResumeUpload(SecurityUtils.currentUserId(), file));
    }

    @GetMapping("/resume/status")
    @Operation(summary = "Check resume upload and extraction status")
    public ApiResponse<ProfileDtos.ResumeParseStatusResponse> getResumeStatus() {
        return ApiResponse.ok(profileService.getResumeStatus(SecurityUtils.currentUserId()));
    }
}
