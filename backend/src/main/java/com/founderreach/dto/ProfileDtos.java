package com.founderreach.dto;

import com.founderreach.entity.ResumeParseStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class ProfileDtos {

    private ProfileDtos() {
    }

    public record SkillDto(
            Long id,
            @NotBlank(message = "Skill name is required") @Size(max = 120) String name,
            @Size(max = 80) String category,
            @Size(max = 50) String proficiency,
            String source
    ) {
    }

    public record EducationDto(
            Long id,
            @NotBlank(message = "Institution is required") @Size(max = 255) String institution,
            @Size(max = 255) String degree,
            @Size(max = 255) String fieldOfStudy,
            @Size(max = 32) String graduationYear,
            @Size(max = 64) String grade
    ) {
    }

    public record ExperienceDto(
            Long id,
            @NotBlank(message = "Organization is required") @Size(max = 255) String organization,
            @NotBlank(message = "Role title is required") @Size(max = 255) String roleTitle,
            @Size(max = 120) String duration,
            @Size(max = 3000) String description,
            boolean isInternship
    ) {
    }

    public record ProjectDto(
            Long id,
            @NotBlank(message = "Project title is required") @Size(max = 255) String title,
            @Size(max = 3000) String description,
            @Size(max = 500) String techStack,
            @Size(max = 500) String projectUrl
    ) {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required") @Size(max = 255) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Please enter a valid email address") @Size(max = 255) String email,
            @Size(max = 255) String headline,
            @Size(max = 255) String location,
            @Size(max = 4000) String careerGoals,
            boolean onboardingCompleted,
            @Valid List<SkillDto> skills,
            @Valid List<EducationDto> educations,
            @Valid List<ExperienceDto> experiences,
            @Valid List<ProjectDto> projects,
            List<String> preferredIndustries,
            List<String> preferredLocations,
            List<String> targetCompanies
    ) {
    }

    public record ProfileResponse(
            Long id,
            Long userId,
            String fullName,
            String email,
            String headline,
            String location,
            String careerGoals,
            String resumeFileName,
            ResumeParseStatus resumeParseStatus,
            Instant resumeParsedAt,
            int completenessScore,
            List<String> missingSections,
            boolean onboardingCompleted,
            List<SkillDto> skills,
            List<EducationDto> educations,
            List<ExperienceDto> experiences,
            List<ProjectDto> projects,
            List<String> preferredIndustries,
            List<String> preferredLocations,
            List<String> targetCompanies
    ) {
    }

    public record ResumeExtractionResponse(
            String fileName,
            ResumeParseStatus status,
            String fullName,
            String email,
            String location,
            List<SkillDto> skills,
            List<EducationDto> educations,
            List<ExperienceDto> experiences,
            List<ProjectDto> projects,
            List<String> detectedInterests,
            String extractedPreviewText,
            String notice
    ) {
    }

    public record ResumeParseStatusResponse(
            String fileName,
            ResumeParseStatus status,
            Instant parsedAt,
            boolean hasExtractedText
    ) {
    }
}
