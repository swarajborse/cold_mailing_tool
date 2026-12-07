package com.founderreach.email;

import com.founderreach.entity.*;
import com.founderreach.util.TextNormalizationUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class RuleBasedEmailGenerationService implements EmailGenerationService {

    @Override
    public GenerationMode mode() {
        return GenerationMode.RULE_BASED;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public GeneratedEmailResult generate(EmailGenerationContext ctx) {
        UserProfile profile = ctx.profile();
        Startup startup = ctx.startup();
        Founder founder = ctx.founder();
        OutreachPurpose purpose = ctx.purpose() != null ? ctx.purpose() : OutreachPurpose.EXPLORING_OPPORTUNITIES;

        List<String> signals = new ArrayList<>();
        String founderFirstName = extractFirstName(founder.getName());
        String userName = profile.getFullName() != null && !profile.getFullName().isBlank()
                ? profile.getFullName().trim()
                : "Candidate";

        String companyFocus = buildCompanyFocusPhrase(startup);
        signals.add("Company area: " + startup.getIndustry());

        List<String> relevantSkills = selectTopSkills(ctx);
        String skillPhrase = relevantSkills.isEmpty()
                ? ""
                : String.join(", ", relevantSkills);
        if (!relevantSkills.isEmpty()) {
            signals.add("Verified user skills: " + skillPhrase);
        }

        String proofSentence = buildProofSentence(profile, skillPhrase, signals);
        String founderBackgroundClause = buildFounderClause(founder, signals);
        String subject = buildSubject(startup, purpose, relevantSkills);
        String askSentence = buildAskSentence(startup, purpose, ctx.customFocusNote(), signals);

        StringBuilder body = new StringBuilder();
        body.append("Hi ").append(founderFirstName).append(",\n\n");
        body.append("I came across ").append(startup.getName())
                .append(" and found your work ").append(companyFocus).append(" compelling.");
        if (!founderBackgroundClause.isEmpty()) {
            body.append(" ").append(founderBackgroundClause);
        }
        body.append("\n\n");
        body.append(proofSentence).append("\n\n");
        body.append(askSentence).append("\n\n");
        body.append("Would you be open to a brief 15-minute chat next week?\n\n");
        body.append("Best,\n").append(userName);

        return new GeneratedEmailResult(
                subject,
                body.toString().trim(),
                GenerationMode.RULE_BASED,
                "deterministic-template-v1",
                signals
        );
    }

    private String extractFirstName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "there";
        }
        String cleaned = fullName.replaceAll("^(Dr\\.|Mr\\.|Ms\\.)\\s+", "").trim();
        String[] parts = cleaned.split("\\s+");
        return parts.length > 0 && !parts[0].isBlank() ? parts[0] : fullName;
    }

    private List<String> selectTopSkills(EmailGenerationContext ctx) {
        if (ctx.match() != null && !ctx.match().matchedSkills().isEmpty()) {
            return ctx.match().matchedSkills().subList(0, Math.min(3, ctx.match().matchedSkills().size()));
        }
        return ctx.profile().getSkills().stream()
                .map(Skill::getName)
                .filter(s -> s != null && !s.isBlank())
                .limit(3)
                .toList();
    }

    private String buildCompanyFocusPhrase(Startup startup) {
        String desc = startup.getDescription() != null ? startup.getDescription().trim() : "";
        if (!desc.isEmpty()) {
            String lower = Character.toLowerCase(desc.charAt(0)) + desc.substring(1);
            lower = lower.replaceAll("\\.$", "");
            if (lower.length() > 110) {
                int cut = lower.lastIndexOf(' ', 105);
                lower = lower.substring(0, cut > 40 ? cut : 105) + "";
            }
            return "building " + lower;
        }
        return "in " + startup.getIndustry();
    }

    private String buildFounderClause(Founder founder, List<String> signals) {
        String bg = TextNormalizationUtil.nullIfBlank(founder.getBackground());
        if (bg == null || bg.equalsIgnoreCase("Not publicly available")) {
            return "";
        }
        String role = TextNormalizationUtil.nullIfBlank(founder.getRole());
        if (role != null && !role.equalsIgnoreCase("Not publicly available")) {
            signals.add("Verified founder role: " + role);
        }
        // Keep only factual background if concise and non-placeholder
        if (bg.length() <= 110 && !bg.toLowerCase(Locale.ROOT).contains("not publicly available")) {
            signals.add("Verified founder background");
            return "As " + (role != null ? role : "a founder") + ", your direction at " + founder.getStartup().getName() + " stood out.";
        }
        return "";
    }

    private String buildProofSentence(UserProfile profile, String skillPhrase, List<String> signals) {
        if (!profile.getExperiences().isEmpty()) {
            Experience exp = profile.getExperiences().get(0);
            signals.add("Experience: " + exp.getRoleTitle() + " at " + exp.getOrganization());
            StringBuilder sb = new StringBuilder();
            sb.append("Previously, I worked as ").append(articleFor(exp.getRoleTitle())).append(" ")
                    .append(exp.getRoleTitle()).append(" at ").append(exp.getOrganization());
            if (!skillPhrase.isEmpty()) {
                sb.append(", working with ").append(skillPhrase);
            }
            if (!profile.getProjects().isEmpty()) {
                Project proj = profile.getProjects().get(0);
                signals.add("Project: " + proj.getTitle());
                sb.append(", and recently built ").append(proj.getTitle());
                if (proj.getTechStack() != null && !proj.getTechStack().isBlank()) {
                    sb.append(" using ").append(proj.getTechStack());
                }
            }
            sb.append(".");
            return sb.toString();
        }

        if (!profile.getProjects().isEmpty()) {
            Project proj = profile.getProjects().get(0);
            signals.add("Project: " + proj.getTitle());
            StringBuilder sb = new StringBuilder();
            sb.append("I recently built ").append(proj.getTitle());
            if (proj.getTechStack() != null && !proj.getTechStack().isBlank()) {
                sb.append(" using ").append(proj.getTechStack());
            } else if (!skillPhrase.isEmpty()) {
                sb.append(" using ").append(skillPhrase);
            }
            if (proj.getDescription() != null && !proj.getDescription().isBlank()) {
                String shortDesc = proj.getDescription().trim().replaceAll("\\.$", "");
                if (shortDesc.length() > 90) {
                    int cut = shortDesc.lastIndexOf(' ', 85);
                    shortDesc = shortDesc.substring(0, cut > 30 ? cut : 85);
                }
                sb.append(" to ").append(Character.toLowerCase(shortDesc.charAt(0))).append(shortDesc.substring(1));
            }
            sb.append(".");
            return sb.toString();
        }

        if (!profile.getEducations().isEmpty()) {
            Education edu = profile.getEducations().get(0);
            signals.add("Education: " + edu.getInstitution());
            String eduDesc = edu.getDegree() != null && !edu.getDegree().isBlank()
                    ? edu.getDegree() + " at " + edu.getInstitution()
                    : edu.getInstitution();
            return "I am currently pursuing " + eduDesc
                    + (!skillPhrase.isEmpty() ? " with hands-on experience in " + skillPhrase : "")
                    + ".";
        }

        if (!skillPhrase.isEmpty()) {
            return "I have been building hands-on software projects using " + skillPhrase + ".";
        }
        return "I am actively building technical projects and looking to contribute to fast-moving product teams.";
    }

    private String buildSubject(Startup startup, OutreachPurpose purpose, List<String> skills) {
        String focus = !skills.isEmpty() ? skills.get(0) : startup.getIndustry();
        return switch (purpose) {
            case INTERNSHIP -> "Exploring " + focus + " Internship Opportunities at " + startup.getName();
            case FULL_TIME_ROLE -> "Engineering & " + focus + " Roles at " + startup.getName();
            case PRODUCT_CHAT -> "Quick Question on " + startup.getName() + "'s " + startup.getIndustry() + " Stack";
            case EXPLORING_OPPORTUNITIES -> "Connecting on " + focus + " Work at " + startup.getName();
        };
    }

    private String buildAskSentence(Startup startup, OutreachPurpose purpose, String customFocusNote, List<String> signals) {
        String baseAsk = switch (purpose) {
            case INTERNSHIP -> "I would value the chance to learn about upcoming internship or early-career engineering needs at "
                    + startup.getName() + " and see where I could contribute.";
            case FULL_TIME_ROLE -> "I am exploring full-time engineering roles in " + startup.getIndustry()
                    + " and would love to hear how your team is approaching upcoming technical challenges at " + startup.getName() + ".";
            case PRODUCT_CHAT -> "I am following " + startup.getIndustry() + " closely and would love to learn more about how your team approaches engineering at "
                    + startup.getName() + ".";
            case EXPLORING_OPPORTUNITIES -> "I would love to learn more about the product and engineering challenges at "
                    + startup.getName() + " and explore whether there might be an opportunity to contribute.";
        };

        String cleanedNote = TextNormalizationUtil.nullIfBlank(customFocusNote);
        if (cleanedNote != null) {
            signals.add("User focus note included");
            return baseAsk + " Specifically, I am keen to discuss " + cleanedNote.replaceAll("\\.$", "") + ".";
        }
        return baseAsk;
    }

    private String articleFor(String word) {
        if (word == null || word.isBlank()) return "a";
        char c = Character.toLowerCase(word.trim().charAt(0));
        return (c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u') ? "an" : "a";
    }
}
