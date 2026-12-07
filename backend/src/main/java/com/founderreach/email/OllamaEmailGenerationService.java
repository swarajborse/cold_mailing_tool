package com.founderreach.email;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.founderreach.config.AppProperties;
import com.founderreach.entity.*;
import com.founderreach.util.TextNormalizationUtil;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OllamaEmailGenerationService implements EmailGenerationService {

    private static final Logger log = LoggerFactory.getLogger(OllamaEmailGenerationService.class);

    private final AppProperties properties;
    private final RestClient ollamaRestClient;
    private final ObjectMapper objectMapper;

    @Override
    public GenerationMode mode() {
        return GenerationMode.OLLAMA_LLM;
    }

    @Override
    public boolean isAvailable() {
        if (!properties.getAi().getOllama().isEnabled()) {
            return false;
        }
        try {
            String resp = ollamaRestClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .body(String.class);
            return resp != null && !resp.isBlank();
        } catch (Exception ex) {
            log.debug("Ollama health ping unavailable: {}", ex.getMessage());
            return false;
        }
    }

    @Override
    public GeneratedEmailResult generate(EmailGenerationContext ctx) {
        if (!properties.getAi().getOllama().isEnabled()) {
            throw new IllegalStateException("Ollama integration is disabled");
        }

        String model = properties.getAi().getOllama().getModel();
        String prompt = buildStrictGroundedPrompt(ctx);

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "prompt", prompt,
                "stream", false,
                "options", Map.of("temperature", 0.3)
        );

        String rawJson = ollamaRestClient.post()
                .uri("/api/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(String.class);

        try {
            JsonNode root = objectMapper.readTree(rawJson);
            String generatedText = root.path("response").asText("");
            if (generatedText.isBlank()) {
                throw new IllegalStateException("Empty response from Ollama");
            }
            ParsedOutput parsed = parseSubjectAndBody(generatedText, ctx);
            List<String> signals = buildSignalsList(ctx);
            return new GeneratedEmailResult(
                    parsed.subject(),
                    parsed.body(),
                    GenerationMode.OLLAMA_LLM,
                    model,
                    signals
            );
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse Ollama email generation output: " + ex.getMessage(), ex);
        }
    }

    private String buildStrictGroundedPrompt(EmailGenerationContext ctx) {
        UserProfile p = ctx.profile();
        Startup s = ctx.startup();
        Founder f = ctx.founder();

        String skills = p.getSkills().stream().map(Skill::getName).limit(6).collect(Collectors.joining(", "));
        String exp = p.getExperiences().stream().limit(2)
                .map(e -> e.getRoleTitle() + " at " + e.getOrganization())
                .collect(Collectors.joining("; "));
        String projects = p.getProjects().stream().limit(2)
                .map(pr -> pr.getTitle() + (pr.getTechStack() != null ? " (" + pr.getTechStack() + ")" : ""))
                .collect(Collectors.joining("; "));
        String edu = p.getEducations().stream().limit(1)
                .map(ed -> (ed.getDegree() != null ? ed.getDegree() + " - " : "") + ed.getInstitution())
                .collect(Collectors.joining("; "));

        return """
                Write a concise, genuine, human-sounding cold outreach email (between 85 and 140 words for the body).
                STRICT GROUNDING RULES:
                1. Use ONLY the verified facts provided below.
                2. NEVER invent shared colleges, past colleagues, metrics, or unprovided founder achievements.
                3. Do NOT use clichés like "I hope this email finds you well", "game-changer", "synergy", or excessive flattery.
                4. Return ONLY two sections in exact format:
                SUBJECT: <single concise subject line>
                BODY:
                <email body>

                VERIFIED USER PROFILE:
                - Name: %s
                - Location: %s
                - Skills: %s
                - Experience: %s
                - Projects: %s
                - Education: %s
                - Career Goals: %s

                VERIFIED STARTUP & FOUNDER:
                - Company: %s
                - Industry: %s
                - Description: %s
                - Founder Name: %s
                - Founder Role: %s
                - Founder Verified Background: %s
                - Outreach Purpose: %s
                - Additional Focus Note: %s
                """.formatted(
                safe(p.getFullName()),
                safe(p.getLocation()),
                safe(skills),
                safe(exp),
                safe(projects),
                safe(edu),
                safe(p.getCareerGoals()),
                s.getName(),
                s.getIndustry(),
                s.getDescription(),
                f.getName(),
                TextNormalizationUtil.displayOrUnavailable(f.getRole()),
                TextNormalizationUtil.displayOrUnavailable(f.getBackground()),
                ctx.purpose() != null ? ctx.purpose().name() : OutreachPurpose.EXPLORING_OPPORTUNITIES.name(),
                safe(ctx.customFocusNote())
        );
    }

    private ParsedOutput parseSubjectAndBody(String text, EmailGenerationContext ctx) {
        String subject = "Connecting regarding " + ctx.startup().getName();
        String body = text.trim();

        int subjIdx = text.indexOf("SUBJECT:");
        int bodyIdx = text.indexOf("BODY:");
        if (subjIdx >= 0 && bodyIdx > subjIdx) {
            subject = text.substring(subjIdx + "SUBJECT:".length(), bodyIdx).trim();
            body = text.substring(bodyIdx + "BODY:".length()).trim();
        } else {
            String[] lines = text.split("\n", 2);
            if (lines.length == 2 && lines[0].toLowerCase().startsWith("subject:")) {
                subject = lines[0].substring(8).trim();
                body = lines[1].trim();
            }
        }
        return new ParsedOutput(subject, body);
    }

    private List<String> buildSignalsList(EmailGenerationContext ctx) {
        List<String> signals = new ArrayList<>();
        signals.add("Company area: " + ctx.startup().getIndustry());
        if (ctx.match() != null && !ctx.match().matchedSkills().isEmpty()) {
            signals.add("Matched skills: " + String.join(", ", ctx.match().matchedSkills()));
        }
        if (!ctx.profile().getExperiences().isEmpty()) {
            Experience exp = ctx.profile().getExperiences().get(0);
            signals.add("Experience: " + exp.getRoleTitle() + " at " + exp.getOrganization());
        }
        if (!ctx.profile().getProjects().isEmpty()) {
            signals.add("Project: " + ctx.profile().getProjects().get(0).getTitle());
        }
        return signals;
    }

    private String safe(String val) {
        return (val == null || val.isBlank()) ? "Not provided" : val.trim();
    }

    private record ParsedOutput(String subject, String body) {
    }
}
