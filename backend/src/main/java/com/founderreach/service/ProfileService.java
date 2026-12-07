package com.founderreach.service;

import com.founderreach.dto.ProfileDtos;
import com.founderreach.entity.*;
import com.founderreach.exception.ResourceNotFoundException;
import com.founderreach.mapper.ProfileMapper;
import com.founderreach.repository.UserProfileRepository;
import com.founderreach.repository.UserRepository;
import com.founderreach.resume.ResumeParserService;
import com.founderreach.util.TextNormalizationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final ResumeParserService resumeParserService;
    private final ProfileMapper profileMapper;

    public record CompletenessBreakdown(int score, List<String> missingSections) {
    }

    @Transactional
    public ProfileDtos.ProfileResponse getOrCreateProfile(Long userId) {
        UserProfile profile = findOrCreate(userId);
        CompletenessBreakdown completeness = computeCompleteness(profile);
        return profileMapper.toResponse(profile, completeness.missingSections());
    }

    @Transactional
    public ProfileDtos.ProfileResponse updateProfile(Long userId, ProfileDtos.UpdateProfileRequest request) {
        UserProfile profile = findOrCreate(userId);
        profile.setFullName(TextNormalizationUtil.truncate(TextNormalizationUtil.sanitizeForPostgres(request.fullName().trim()), 255));
        profile.setEmail(TextNormalizationUtil.truncate(TextNormalizationUtil.sanitizeForPostgres(request.email().trim().toLowerCase()), 255));
        profile.setHeadline(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(request.headline()), 255));
        profile.setLocation(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(request.location()), 255));
        profile.setCareerGoals(TextNormalizationUtil.nullIfBlank(request.careerGoals()));
        profile.setOnboardingCompleted(request.onboardingCompleted());

        if (profile.getResumeParseStatus() == ResumeParseStatus.EXTRACTED_PENDING_REVIEW) {
            profile.setResumeParseStatus(ResumeParseStatus.SAVED);
        }

        // Replace skills safely deduplicating by name
        profile.getSkills().clear();
        if (request.skills() != null) {
            Set<String> seenSkills = new LinkedHashSet<>();
            for (ProfileDtos.SkillDto s : request.skills()) {
                if (s == null || s.name() == null || s.name().isBlank()) continue;
                String cleanName = TextNormalizationUtil.truncate(TextNormalizationUtil.sanitizeForPostgres(s.name().trim()), 120);
                if (cleanName.isBlank() || !seenSkills.add(cleanName.toLowerCase())) continue;
                Skill skill = new Skill();
                skill.setProfile(profile);
                skill.setName(cleanName);
                skill.setCategory(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(s.category()), 80));
                skill.setProficiency(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(s.proficiency()), 50));
                skill.setSource(s.source() != null && !s.source().isBlank() ? s.source() : "MANUAL");
                profile.getSkills().add(skill);
            }
        }

        profile.getEducations().clear();
        if (request.educations() != null) {
            for (ProfileDtos.EducationDto e : request.educations()) {
                if (e == null || e.institution() == null || e.institution().isBlank()) continue;
                Education edu = new Education();
                edu.setProfile(profile);
                edu.setInstitution(TextNormalizationUtil.truncate(TextNormalizationUtil.sanitizeForPostgres(e.institution().trim()), 255));
                edu.setDegree(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(e.degree()), 255));
                edu.setFieldOfStudy(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(e.fieldOfStudy()), 255));
                edu.setGraduationYear(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(e.graduationYear()), 32));
                edu.setGrade(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(e.grade()), 64));
                profile.getEducations().add(edu);
            }
        }

        profile.getExperiences().clear();
        if (request.experiences() != null) {
            for (ProfileDtos.ExperienceDto expDto : request.experiences()) {
                if (expDto == null || expDto.organization() == null || expDto.organization().isBlank()) continue;
                Experience exp = new Experience();
                exp.setProfile(profile);
                exp.setOrganization(TextNormalizationUtil.truncate(TextNormalizationUtil.sanitizeForPostgres(expDto.organization().trim()), 255));
                String rawRole = expDto.roleTitle() != null && !expDto.roleTitle().isBlank() ? expDto.roleTitle().trim() : "Intern / Contributor";
                exp.setRoleTitle(TextNormalizationUtil.truncate(TextNormalizationUtil.sanitizeForPostgres(rawRole), 255));
                exp.setDuration(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(expDto.duration()), 120));
                exp.setDescription(TextNormalizationUtil.nullIfBlank(expDto.description()));
                exp.setIsInternship(expDto.isInternship());
                profile.getExperiences().add(exp);
            }
        }

        profile.getProjects().clear();
        if (request.projects() != null) {
            for (ProfileDtos.ProjectDto projDto : request.projects()) {
                if (projDto == null || projDto.title() == null || projDto.title().isBlank()) continue;
                Project proj = new Project();
                proj.setProfile(profile);
                proj.setTitle(TextNormalizationUtil.truncate(TextNormalizationUtil.sanitizeForPostgres(projDto.title().trim()), 255));
                proj.setDescription(TextNormalizationUtil.nullIfBlank(projDto.description()));
                proj.setTechStack(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(projDto.techStack()), 500));
                proj.setProjectUrl(TextNormalizationUtil.truncate(TextNormalizationUtil.nullIfBlank(projDto.projectUrl()), 500));
                profile.getProjects().add(proj);
            }
        }

        profile.getPreferredIndustries().clear();
        if (request.preferredIndustries() != null) {
            request.preferredIndustries().stream()
                    .map(TextNormalizationUtil::nullIfBlank)
                    .filter(v -> v != null)
                    .forEach(profile.getPreferredIndustries()::add);
        }

        profile.getPreferredLocations().clear();
        if (request.preferredLocations() != null) {
            request.preferredLocations().stream()
                    .map(TextNormalizationUtil::nullIfBlank)
                    .filter(v -> v != null)
                    .forEach(profile.getPreferredLocations()::add);
        }

        profile.getTargetCompanies().clear();
        if (request.targetCompanies() != null) {
            request.targetCompanies().stream()
                    .map(TextNormalizationUtil::nullIfBlank)
                    .filter(v -> v != null)
                    .forEach(profile.getTargetCompanies()::add);
        }

        CompletenessBreakdown completeness = computeCompleteness(profile);
        profile.setCompletenessScore(completeness.score());

        UserProfile saved = profileRepository.save(profile);
        return profileMapper.toResponse(saved, completeness.missingSections());
    }

    @Transactional
    public ProfileDtos.ResumeExtractionResponse processResumeUpload(Long userId, MultipartFile file) {
        UserProfile profile = findOrCreate(userId);
        ResumeParserService.ParsedResume parsed = resumeParserService.parseResume(file);

        profile.setResumeFileName(parsed.extraction().fileName());
        profile.setResumeRawText(parsed.rawText());
        profile.setResumeParseStatus(parsed.extraction().status());
        profile.setResumeParsedAt(Instant.now());
        profileRepository.save(profile);

        return parsed.extraction();
    }

    @Transactional(readOnly = true)
    public ProfileDtos.ResumeParseStatusResponse getResumeStatus(Long userId) {
        UserProfile profile = findOrCreate(userId);
        return new ProfileDtos.ResumeParseStatusResponse(
                profile.getResumeFileName(),
                profile.getResumeParseStatus(),
                profile.getResumeParsedAt(),
                profile.getResumeRawText() != null && !profile.getResumeRawText().isBlank()
        );
    }

    public CompletenessBreakdown computeCompleteness(UserProfile profile) {
        int score = 0;
        List<String> missing = new ArrayList<>();

        if (profile.getFullName() != null && !profile.getFullName().isBlank()
                && profile.getEmail() != null && !profile.getEmail().isBlank()) {
            score += 15;
        } else {
            missing.add("Basic identity (name & email)");
        }

        if (profile.getHeadline() != null && !profile.getHeadline().isBlank()
                && profile.getLocation() != null && !profile.getLocation().isBlank()) {
            score += 10;
        } else {
            missing.add("Headline & current location");
        }

        if (!profile.getEducations().isEmpty()) {
            score += 15;
        } else {
            missing.add("Education history");
        }

        if (profile.getSkills().size() >= 3) {
            score += 20;
        } else {
            missing.add("At least 3 technical or domain skills");
        }

        if (!profile.getExperiences().isEmpty() || !profile.getProjects().isEmpty()) {
            score += 20;
        } else {
            missing.add("At least 1 internship/work experience or project");
        }

        if (!profile.getPreferredIndustries().isEmpty() && !profile.getPreferredLocations().isEmpty()) {
            score += 10;
        } else {
            missing.add("Preferred industries and locations");
        }

        if (profile.getCareerGoals() != null && !profile.getCareerGoals().isBlank()) {
            score += 10;
        } else {
            missing.add("Career goals summary");
        }

        return new CompletenessBreakdown(Math.min(100, score), missing);
    }

    private UserProfile findOrCreate(Long userId) {
        return profileRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            UserProfile created = new UserProfile();
            created.setUser(user);
            created.setFullName(user.getFullName());
            created.setEmail(user.getEmail());
            created.setCompletenessScore(15);
            return profileRepository.save(created);
        });
    }
}
