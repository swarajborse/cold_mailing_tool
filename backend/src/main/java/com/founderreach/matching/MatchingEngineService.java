package com.founderreach.matching;

import com.founderreach.config.MatchingProperties;
import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.*;
import com.founderreach.util.TextNormalizationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class MatchingEngineService {

    private final MatchingProperties weights;

    private static final Map<String, Set<String>> INDUSTRY_TECH_SIGNALS = Map.ofEntries(
            Map.entry("ai", Set.of("python", "pytorch", "tensorflow", "llm", "rag", "nlp", "machine learning", "deep learning", "fastapi", "typescript", "react", "api", "docker")),
            Map.entry("developer tools", Set.of("java", "spring boot", "go", "rust", "typescript", "react", "docker", "kubernetes", "graphql", "rest api", "postgresql", "opentelemetry", "testing", "ci/cd", "git")),
            Map.entry("observability", Set.of("go", "opentelemetry", "kubernetes", "docker", "prometheus", "java", "distributed systems", "postgresql", "react", "typescript")),
            Map.entry("low-code", Set.of("typescript", "react", "node.js", "java", "postgresql", "docker", "rest api", "graphql", "javascript")),
            Map.entry("fintech", Set.of("java", "spring boot", "microservices", "postgresql", "kafka", "redis", "python", "go", "rest api", "sql", "react", "docker", "system design")),
            Map.entry("saas", Set.of("java", "spring boot", "typescript", "react", "node.js", "postgresql", "aws", "docker", "rest api", "product management")),
            Map.entry("cybersecurity", Set.of("python", "go", "java", "aws", "docker", "kubernetes", "linux", "security", "rest api")),
            Map.entry("spacetech", Set.of("c++", "python", "embedded c", "matlab", "cad", "linux", "simulation", "data engineering")),
            Map.entry("climatetech", Set.of("embedded c", "python", "c++", "iot", "data engineering", "java", "postgresql")),
            Map.entry("healthtech", Set.of("python", "java", "spring boot", "react", "postgresql", "aws", "machine learning", "data engineering")),
            Map.entry("edtech", Set.of("react", "typescript", "python", "llm", "node.js", "postgresql", "machine learning")),
            Map.entry("logistics", Set.of("java", "spring boot", "go", "kafka", "postgresql", "redis", "microservices", "react", "aws"))
    );

    public StartupDtos.MatchBreakdownDto scoreMatch(UserProfile profile, Startup startup) {
        if (profile == null) {
            return null;
        }

        List<String> userSkills = profile.getSkills().stream()
                .map(Skill::getName)
                .filter(Objects::nonNull)
                .toList();

        // 1. Skill Match (0-100)
        Set<String> startupTechContext = resolveStartupTechKeywords(startup);
        Set<String> startupTextTokens = TextNormalizationUtil.tokenizeMeaningful(
                startup.getIndustry() + " " + startup.getDescription()
        );
        Set<String> allProjectTech = new LinkedHashSet<>();
        for (Project p : profile.getProjects()) {
            allProjectTech.addAll(TextNormalizationUtil.tokenizeMeaningful(p.getTechStack()));
        }

        List<String> matchedSkills = new ArrayList<>();
        for (String skill : userSkills) {
            String normSkill = skill.toLowerCase(Locale.ROOT).trim();
            if (startupTechContext.contains(normSkill) || startupTextTokens.contains(normSkill)) {
                matchedSkills.add(skill);
            }
        }
        // Also check project tech tokens not already in skill list
        for (String pTech : allProjectTech) {
            if (startupTechContext.contains(pTech)
                    && matchedSkills.stream().noneMatch(s -> s.equalsIgnoreCase(pTech))) {
                matchedSkills.add(pTech);
            }
        }

        int skillScore;
        if (userSkills.isEmpty() && allProjectTech.isEmpty()) {
            skillScore = 25; // Neutral baseline when user hasn't added skills yet
        } else if (matchedSkills.isEmpty()) {
            skillScore = 20;
        } else {
            double ratio = Math.min(1.0, matchedSkills.size() / 4.0);
            skillScore = (int) Math.round(45 + ratio * 55);
        }

        // 2. Industry Match (0-100)
        List<String> matchedIndustries = new ArrayList<>();
        String startupIndustryLower = TextNormalizationUtil.normalize(startup.getIndustry());
        String startupDescLower = TextNormalizationUtil.normalize(startup.getDescription());
        for (String pref : profile.getPreferredIndustries()) {
            String normPref = TextNormalizationUtil.normalize(pref);
            Set<String> prefTokens = TextNormalizationUtil.tokenizeMeaningful(normPref);
            boolean directMatch = startupIndustryLower.contains(normPref) || normPref.contains(startupIndustryLower);
            boolean tokenMatch = prefTokens.stream().anyMatch(t -> startupIndustryLower.contains(t) || startupDescLower.contains(t));
            if (directMatch || tokenMatch) {
                matchedIndustries.add(pref);
            }
        }

        int industryScore;
        if (profile.getPreferredIndustries().isEmpty()) {
            industryScore = 40;
        } else if (!matchedIndustries.isEmpty()) {
            industryScore = 95;
        } else {
            industryScore = 15;
        }

        // 3. Career Interest & Target Company Match (0-100)
        boolean targetCompanyMatch = profile.getTargetCompanies().stream()
                .anyMatch(tc -> tc.trim().equalsIgnoreCase(startup.getName()));

        Set<String> goalTokens = TextNormalizationUtil.tokenizeMeaningful(
                (profile.getCareerGoals() != null ? profile.getCareerGoals() : "") + " "
                        + (profile.getHeadline() != null ? profile.getHeadline() : "")
        );
        long goalOverlap = goalTokens.stream().filter(startupTextTokens::contains).count();
        int careerInterestScore;
        if (targetCompanyMatch) {
            careerInterestScore = 100;
        } else if (goalTokens.isEmpty()) {
            careerInterestScore = 35;
        } else {
            careerInterestScore = (int) Math.min(95, 30 + goalOverlap * 22);
        }

        // 4. Experience & Project Relevance (0-100)
        Set<String> expProjTokens = new LinkedHashSet<>();
        for (Experience exp : profile.getExperiences()) {
            expProjTokens.addAll(TextNormalizationUtil.tokenizeMeaningful(exp.getRoleTitle() + " " + exp.getDescription()));
        }
        for (Project proj : profile.getProjects()) {
            expProjTokens.addAll(TextNormalizationUtil.tokenizeMeaningful(proj.getTitle() + " " + proj.getDescription() + " " + proj.getTechStack()));
        }
        long expTechOverlap = expProjTokens.stream()
                .filter(t -> startupTechContext.contains(t) || startupTextTokens.contains(t))
                .count();

        int experienceScore;
        if (profile.getExperiences().isEmpty() && profile.getProjects().isEmpty()) {
            experienceScore = profile.getEducations().isEmpty() ? 20 : 40;
        } else {
            int base = profile.getExperiences().isEmpty() ? 40 : 50;
            experienceScore = (int) Math.min(100, base + expTechOverlap * 15);
        }

        // 5. Location Match (0-100)
        List<String> matchedLocations = new ArrayList<>();
        String startupCity = TextNormalizationUtil.normalizeCity(startup.getLocation());
        for (String prefLoc : profile.getPreferredLocations()) {
            String normLoc = TextNormalizationUtil.normalizeCity(prefLoc);
            if (normLoc.equals("remote") || startupCity.contains(normLoc) || normLoc.contains(startupCity)) {
                matchedLocations.add(prefLoc);
            }
        }
        if (matchedLocations.isEmpty() && profile.getLocation() != null && !profile.getLocation().isBlank()) {
            String userCity = TextNormalizationUtil.normalizeCity(profile.getLocation());
            if (startupCity.contains(userCity) || userCity.contains(startupCity)) {
                matchedLocations.add(profile.getLocation());
            }
        }

        int locationScore;
        if (profile.getPreferredLocations().isEmpty() && (profile.getLocation() == null || profile.getLocation().isBlank())) {
            locationScore = 50;
        } else if (!matchedLocations.isEmpty()) {
            locationScore = 100;
        } else {
            locationScore = 25;
        }

        // Weighted total normalized to 0-100
        double totalWeight = weights.totalWeight();
        double weighted = (
                weights.getSkill() * skillScore
                        + weights.getIndustry() * industryScore
                        + weights.getCareerInterest() * careerInterestScore
                        + weights.getExperience() * experienceScore
                        + weights.getLocation() * locationScore
        ) / totalWeight;
        int overallScore = (int) Math.max(0, Math.min(100, Math.round(weighted)));

        Map<String, Double> weightMap = new LinkedHashMap<>();
        weightMap.put("skill", weights.getSkill());
        weightMap.put("industry", weights.getIndustry());
        weightMap.put("careerInterest", weights.getCareerInterest());
        weightMap.put("experience", weights.getExperience());
        weightMap.put("location", weights.getLocation());

        String explanation = buildExplanation(
                overallScore, startup, matchedSkills, matchedIndustries, matchedLocations, targetCompanyMatch, profile
        );

        return new StartupDtos.MatchBreakdownDto(
                overallScore,
                skillScore,
                industryScore,
                careerInterestScore,
                experienceScore,
                locationScore,
                weightMap,
                matchedSkills,
                matchedIndustries,
                matchedLocations,
                targetCompanyMatch,
                explanation,
                "Algorithmic recommendation derived transparently from your saved profile and verified startup attributes (not an externally verified endorsement)."
        );
    }

    private Set<String> resolveStartupTechKeywords(Startup startup) {
        Set<String> keywords = new LinkedHashSet<>();
        String combined = (startup.getIndustry() + " " + startup.getDescription()).toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Set<String>> entry : INDUSTRY_TECH_SIGNALS.entrySet()) {
            if (combined.contains(entry.getKey())) {
                keywords.addAll(entry.getValue());
            }
        }
        keywords.addAll(TextNormalizationUtil.tokenizeMeaningful(combined));
        return keywords;
    }

    private String buildExplanation(
            int overallScore,
            Startup startup,
            List<String> matchedSkills,
            List<String> matchedIndustries,
            List<String> matchedLocations,
            boolean targetCompanyMatch,
            UserProfile profile
    ) {
        String tier = overallScore >= 75 ? "Strong match" : (overallScore >= 55 ? "Good match" : "Exploratory match");
        List<String> reasons = new ArrayList<>();

        if (targetCompanyMatch) {
            reasons.add(startup.getName() + " is on your target companies list");
        }
        if (!matchedSkills.isEmpty()) {
            List<String> topSkills = matchedSkills.subList(0, Math.min(3, matchedSkills.size()));
            reasons.add("you have relevant skills (" + String.join(", ", topSkills) + ")");
        }
        if (!matchedIndustries.isEmpty()) {
            reasons.add("the company operates in your preferred domain (" + startup.getIndustry() + ")");
        }
        if (!profile.getExperiences().isEmpty() || !profile.getProjects().isEmpty()) {
            reasons.add("you bring hands-on project or internship experience");
        }
        if (!matchedLocations.isEmpty()) {
            reasons.add("location aligns with " + startup.getLocation());
        }

        if (reasons.isEmpty()) {
            return tier + " (" + overallScore + "/100): Complete more skills, preferred industries, and projects in your profile to sharpen relevance ranking for " + startup.getName() + ".";
        }
        return tier + " (" + overallScore + "/100) because " + String.join(", and ", reasons) + ".";
    }
}
