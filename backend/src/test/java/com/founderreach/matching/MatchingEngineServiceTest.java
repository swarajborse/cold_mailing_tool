package com.founderreach.matching;

import com.founderreach.config.MatchingProperties;
import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MatchingEngineServiceTest {

    private MatchingEngineService matchingEngine;

    @BeforeEach
    void setUp() {
        MatchingProperties properties = new MatchingProperties();
        properties.setSkill(0.30);
        properties.setIndustry(0.25);
        properties.setCareerInterest(0.20);
        properties.setExperience(0.15);
        properties.setLocation(0.10);
        matchingEngine = new MatchingEngineService(properties);
    }

    @Test
    void ranksStrongRelevantStartupHigherThanMismatchedDomain() {
        UserProfile profile = buildBackendProfile();

        Startup devToolsStartup = buildStartup(
                "SigNoz",
                "Developer Tools & Observability",
                "Bengaluru",
                "Open-source application performance monitoring and distributed observability built on OpenTelemetry."
        );
        Startup spaceStartup = buildStartup(
                "Agnikul Cosmos",
                "SpaceTech & DeepTech",
                "Chennai",
                "Private aerospace startup building 3D-printed orbital rocket engines."
        );

        StartupDtos.MatchBreakdownDto devToolsMatch = matchingEngine.scoreMatch(profile, devToolsStartup);
        StartupDtos.MatchBreakdownDto spaceMatch = matchingEngine.scoreMatch(profile, spaceStartup);

        assertThat(devToolsMatch.overallScore()).isBetween(75, 100);
        assertThat(spaceMatch.overallScore()).isLessThan(devToolsMatch.overallScore());
        assertThat(devToolsMatch.matchedSkills()).contains("Java", "Spring Boot", "Docker");
        assertThat(devToolsMatch.targetCompanyMatch()).isTrue();
        assertThat(devToolsMatch.explanation()).contains("Strong match");
        assertThat(devToolsMatch.factualBasisNotice()).contains("Algorithmic recommendation");
    }

    @Test
    void normalizesScoresWithinZeroToHundredEvenWithIncompleteProfile() {
        UserProfile emptyProfile = new UserProfile();
        emptyProfile.setFullName("New User");
        emptyProfile.setEmail("new@example.com");

        Startup startup = buildStartup("Setu", "Fintech Infrastructure", "Bengaluru", "India Stack fintech APIs.");
        StartupDtos.MatchBreakdownDto match = matchingEngine.scoreMatch(emptyProfile, startup);

        assertThat(match.overallScore()).isBetween(0, 100);
        assertThat(match.explanation()).contains("Complete more skills");
    }

    private UserProfile buildBackendProfile() {
        UserProfile profile = new UserProfile();
        profile.setFullName("Arjun Mehta");
        profile.setEmail("arjun@example.com");
        profile.setLocation("Bengaluru");
        profile.setHeadline("Backend Engineer");
        profile.setCareerGoals("Looking to build observability and developer tools infrastructure in India.");
        profile.setPreferredIndustries(Set.of("Developer Tools & Observability"));
        profile.setPreferredLocations(Set.of("Bengaluru"));
        profile.setTargetCompanies(Set.of("SigNoz"));

        for (String name : List.of("Java", "Spring Boot", "PostgreSQL", "Docker", "OpenTelemetry")) {
            Skill s = new Skill();
            s.setProfile(profile);
            s.setName(name);
            profile.getSkills().add(s);
        }

        Experience exp = new Experience();
        exp.setProfile(profile);
        exp.setOrganization("CloudScale");
        exp.setRoleTitle("Backend Intern");
        exp.setDescription("Built observability pipelines and REST APIs using Java and Spring Boot.");
        profile.getExperiences().add(exp);

        return profile;
    }

    private Startup buildStartup(String name, String industry, String location, String description) {
        Startup s = new Startup();
        s.setName(name);
        s.setIndustry(industry);
        s.setLocation(location);
        s.setDescription(description);
        s.setWebsite("https://example.com");
        return s;
    }
}
