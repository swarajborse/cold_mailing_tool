package com.founderreach.mapper;

import com.founderreach.dto.ProfileDtos;
import com.founderreach.entity.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ProfileMapper {

    public ProfileDtos.ProfileResponse toResponse(UserProfile profile, List<String> missingSections) {
        return new ProfileDtos.ProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getFullName(),
                profile.getEmail(),
                profile.getHeadline(),
                profile.getLocation(),
                profile.getCareerGoals(),
                profile.getResumeFileName(),
                profile.getResumeParseStatus(),
                profile.getResumeParsedAt(),
                profile.getCompletenessScore() != null ? profile.getCompletenessScore() : 0,
                missingSections,
                Boolean.TRUE.equals(profile.getOnboardingCompleted()),
                profile.getSkills().stream().map(this::toSkillDto).toList(),
                profile.getEducations().stream().map(this::toEducationDto).toList(),
                profile.getExperiences().stream().map(this::toExperienceDto).toList(),
                profile.getProjects().stream().map(this::toProjectDto).toList(),
                new ArrayList<>(profile.getPreferredIndustries()),
                new ArrayList<>(profile.getPreferredLocations()),
                new ArrayList<>(profile.getTargetCompanies())
        );
    }

    public ProfileDtos.SkillDto toSkillDto(Skill skill) {
        return new ProfileDtos.SkillDto(
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                skill.getProficiency(),
                skill.getSource()
        );
    }

    public ProfileDtos.EducationDto toEducationDto(Education edu) {
        return new ProfileDtos.EducationDto(
                edu.getId(),
                edu.getInstitution(),
                edu.getDegree(),
                edu.getFieldOfStudy(),
                edu.getGraduationYear(),
                edu.getGrade()
        );
    }

    public ProfileDtos.ExperienceDto toExperienceDto(Experience exp) {
        return new ProfileDtos.ExperienceDto(
                exp.getId(),
                exp.getOrganization(),
                exp.getRoleTitle(),
                exp.getDuration(),
                exp.getDescription(),
                Boolean.TRUE.equals(exp.getIsInternship())
        );
    }

    public ProfileDtos.ProjectDto toProjectDto(Project project) {
        return new ProfileDtos.ProjectDto(
                project.getId(),
                project.getTitle(),
                project.getDescription(),
                project.getTechStack(),
                project.getProjectUrl()
        );
    }
}
