package com.founderreach.resume;

import com.founderreach.dto.ProfileDtos;
import com.founderreach.entity.ResumeParseStatus;
import com.founderreach.exception.BadRequestException;
import com.founderreach.util.TextNormalizationUtil;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ResumeParserService {

    private static final long MAX_FILE_BYTES = 5L * 1024L * 1024L;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");
    private static final Pattern YEAR_PATTERN = Pattern.compile("(19\\d{2}|20\\d{2})");
    private static final Pattern DEGREE_PATTERN = Pattern.compile(
            "\\b(B\\.?Tech|M\\.?Tech|B\\.?E\\.?|M\\.?E\\.?|B\\.?Sc|M\\.?Sc|BCA|MCA|MBA|Ph\\.?D|Bachelor|Master)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final List<String> KNOWN_SKILLS = List.of(
            "Java", "Spring Boot", "Spring Security", "Hibernate", "PostgreSQL", "MySQL", "MongoDB", "Redis",
            "Python", "FastAPI", "Django", "Flask", "JavaScript", "TypeScript", "React", "Next.js", "Node.js",
            "Express", "Tailwind CSS", "HTML", "CSS", "Go", "Rust", "C++", "C", "Kotlin", "Swift",
            "Docker", "Kubernetes", "AWS", "GCP", "Azure", "Linux", "Git", "CI/CD", "GitHub Actions",
            "Kafka", "RabbitMQ", "GraphQL", "REST API", "Microservices", "OpenTelemetry", "Prometheus",
            "TensorFlow", "PyTorch", "Scikit-learn", "LLM", "LangChain", "RAG", "NLP", "Machine Learning",
            "Deep Learning", "Data Engineering", "Apache Spark", "SQL", "Pandas", "NumPy",
            "Figma", "Product Management", "System Design", "Distributed Systems", "Testing", "JUnit",
            "Selenium", "Playwright", "Vitest", "Embedded C", "ROS", "MATLAB", "CAD"
    );

    private static final Map<String, String> SKILL_CATEGORIES = Map.ofEntries(
            Map.entry("Java", "Backend"),
            Map.entry("Spring Boot", "Backend"),
            Map.entry("Spring Security", "Backend"),
            Map.entry("Hibernate", "Backend"),
            Map.entry("Python", "Backend / AI"),
            Map.entry("FastAPI", "Backend"),
            Map.entry("Django", "Backend"),
            Map.entry("Go", "Backend"),
            Map.entry("Rust", "Systems"),
            Map.entry("Node.js", "Backend"),
            Map.entry("TypeScript", "Frontend / Full-Stack"),
            Map.entry("JavaScript", "Frontend / Full-Stack"),
            Map.entry("React", "Frontend"),
            Map.entry("Next.js", "Frontend"),
            Map.entry("Tailwind CSS", "Frontend"),
            Map.entry("PostgreSQL", "Database"),
            Map.entry("MySQL", "Database"),
            Map.entry("MongoDB", "Database"),
            Map.entry("Redis", "Database"),
            Map.entry("Docker", "DevOps"),
            Map.entry("Kubernetes", "DevOps"),
            Map.entry("AWS", "Cloud"),
            Map.entry("GCP", "Cloud"),
            Map.entry("Machine Learning", "AI / ML"),
            Map.entry("PyTorch", "AI / ML"),
            Map.entry("TensorFlow", "AI / ML"),
            Map.entry("LLM", "AI / ML"),
            Map.entry("RAG", "AI / ML"),
            Map.entry("NLP", "AI / ML")
    );

    private static final List<String> INDIAN_LOCATIONS = List.of(
            "Bengaluru", "Bangalore", "Mumbai", "Hyderabad", "Chennai", "Pune",
            "Delhi", "New Delhi", "Gurugram", "Gurgaon", "Noida", "Kolkata", "Ahmedabad", "Surat"
    );

    private static final Map<String, String> DOMAIN_KEYWORDS = Map.ofEntries(
            Map.entry("fintech", "Fintech"),
            Map.entry("payments", "Fintech"),
            Map.entry("banking", "Fintech"),
            Map.entry("machine learning", "AI & Machine Learning"),
            Map.entry("artificial intelligence", "AI & Machine Learning"),
            Map.entry("llm", "AI & Machine Learning"),
            Map.entry("developer tools", "Developer Tools"),
            Map.entry("observability", "Developer Tools"),
            Map.entry("saas", "B2B SaaS"),
            Map.entry("healthtech", "HealthTech"),
            Map.entry("healthcare", "HealthTech"),
            Map.entry("climate", "ClimateTech"),
            Map.entry("electric vehicle", "ClimateTech & EV Mobility"),
            Map.entry("space", "SpaceTech & DeepTech"),
            Map.entry("edtech", "EdTech")
    );

    public record ParsedResume(
            ProfileDtos.ResumeExtractionResponse extraction,
            String rawText
    ) {
    }

    public ParsedResume parseResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please upload a non-empty PDF or DOCX resume file.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BadRequestException("Resume file exceeds 5MB limit.");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename().trim() : "resume";
        String lowerName = originalName.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(".pdf") && !lowerName.endsWith(".docx")) {
            throw new BadRequestException("Unsupported file type. Only PDF (.pdf) and Word (.docx) resumes are allowed.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Could not read uploaded resume bytes.");
        }

        String rawText;
        if (lowerName.endsWith(".pdf")) {
            validatePdfMagic(bytes);
            rawText = extractPdfText(bytes);
        } else {
            validateDocxMagic(bytes);
            rawText = extractDocxText(bytes);
        }

        return buildExtractionResult(originalName, rawText);
    }

    public ParsedResume parsePlainTextForTesting(String fileName, String rawText) {
        return buildExtractionResult(fileName, rawText);
    }

    private void validatePdfMagic(byte[] bytes) {
        if (bytes.length < 4 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D' || bytes[3] != 'F') {
            throw new BadRequestException("Invalid PDF file signature.");
        }
    }

    private void validateDocxMagic(byte[] bytes) {
        if (bytes.length < 2 || bytes[0] != 'P' || bytes[1] != 'K') {
            throw new BadRequestException("Invalid DOCX archive signature.");
        }
    }

    private String extractPdfText(byte[] bytes) {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (IOException ex) {
            throw new BadRequestException("Unable to extract text from PDF resume: " + ex.getMessage());
        }
    }

    private String extractDocxText(byte[] bytes) {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to extract text from DOCX resume: " + ex.getMessage());
        }
    }

    private ParsedResume buildExtractionResult(String fileName, String rawText) {
        String safeFileName = TextNormalizationUtil.truncate(
                TextNormalizationUtil.sanitizeForPostgres(fileName != null ? fileName : "resume"),
                250
        );
        String sanitized = TextNormalizationUtil.sanitizeForPostgres(rawText);
        String safeText = sanitized == null ? "" : sanitized.replace("\r\n", "\n").trim();
        if (safeText.isBlank()) {
            ProfileDtos.ResumeExtractionResponse emptyResp = new ProfileDtos.ResumeExtractionResponse(
                    safeFileName,
                    ResumeParseStatus.FAILED,
                    null, null, null,
                    List.of(), List.of(), List.of(), List.of(), List.of(),
                    "",
                    "No selectable text was found in this document (it may be a scanned image PDF). Please enter your profile details manually."
            );
            return new ParsedResume(emptyResp, "");
        }

        List<String> lines = Arrays.stream(safeText.split("\n"))
                .map(String::trim)
                .filter(l -> !l.isEmpty())
                .toList();

        String extractedName = extractName(lines);
        String extractedEmail = extractEmail(safeText);
        String extractedLocation = extractLocation(safeText);
        List<ProfileDtos.SkillDto> skills = extractSkills(safeText);
        List<ProfileDtos.EducationDto> educations = extractEducations(lines);
        List<ProfileDtos.ExperienceDto> experiences = extractExperiences(lines);
        List<ProfileDtos.ProjectDto> projects = extractProjects(lines);
        List<String> interests = extractInterests(safeText);

        String preview = safeText.length() > 1500 ? safeText.substring(0, 1500) + "..." : safeText;
        String notice = "Extracted directly from your uploaded resume without inventing missing fields. Review and edit everything before saving.";

        ProfileDtos.ResumeExtractionResponse response = new ProfileDtos.ResumeExtractionResponse(
                safeFileName,
                ResumeParseStatus.EXTRACTED_PENDING_REVIEW,
                extractedName,
                extractedEmail,
                extractedLocation,
                skills,
                educations,
                experiences,
                projects,
                interests,
                preview,
                notice
        );
        return new ParsedResume(response, safeText);
    }

    private String extractName(List<String> lines) {
        for (int i = 0; i < Math.min(lines.size(), 5); i++) {
            String line = lines.get(i);
            String lower = line.toLowerCase(Locale.ROOT);
            if (lower.contains("resume") || lower.contains("curriculum vitae") || lower.equals("cv")) {
                continue;
            }
            if (EMAIL_PATTERN.matcher(line).find() || line.contains("http") || line.matches(".*\\d{6,}.*")) {
                continue;
            }
            if (line.length() >= 3 && line.length() <= 60 && line.split("\\s+").length <= 5) {
                return line;
            }
        }
        return null;
    }

    private String extractEmail(String text) {
        Matcher matcher = EMAIL_PATTERN.matcher(text);
        return matcher.find() ? matcher.group() : null;
    }

    private String extractLocation(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (String city : INDIAN_LOCATIONS) {
            if (lower.contains(city.toLowerCase(Locale.ROOT))) {
                return city.equalsIgnoreCase("Bangalore") ? "Bengaluru" : city;
            }
        }
        return null;
    }

    private List<ProfileDtos.SkillDto> extractSkills(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        List<ProfileDtos.SkillDto> found = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        for (String skill : KNOWN_SKILLS) {
            String token = skill.toLowerCase(Locale.ROOT);
            boolean matched;
            if (token.length() <= 2 || token.equals("c++")) {
                Pattern p = Pattern.compile("(?i)(^|[^a-z0-9])" + Pattern.quote(token) + "([^a-z0-9]|$)");
                matched = p.matcher(lower).find();
            } else {
                Pattern p = Pattern.compile("(?i)\\b" + Pattern.quote(token) + "\\b");
                matched = p.matcher(lower).find();
            }
            if (matched && seen.add(skill.toLowerCase(Locale.ROOT))) {
                found.add(new ProfileDtos.SkillDto(
                        null,
                        skill,
                        SKILL_CATEGORIES.getOrDefault(skill, "Technical"),
                        "Extracted",
                        "RESUME"
                ));
            }
        }
        return found;
    }

    private List<ProfileDtos.EducationDto> extractEducations(List<String> lines) {
        List<ProfileDtos.EducationDto> educations = new ArrayList<>();
        boolean inEducationSection = false;

        for (String line : lines) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (isSectionHeader(lower)) {
                inEducationSection = lower.contains("education") || lower.contains("academic");
                continue;
            }
            boolean looksLikeEdu = DEGREE_PATTERN.matcher(line).find()
                    || (inEducationSection && (lower.contains("university") || lower.contains("institute")
                    || lower.contains("college") || lower.contains("iit") || lower.contains("nit") || lower.contains("bits")));
            if (looksLikeEdu) {
                String degree = null;
                Matcher degMatcher = DEGREE_PATTERN.matcher(line);
                if (degMatcher.find()) {
                    degree = degMatcher.group();
                }
                String year = null;
                Matcher yrMatcher = YEAR_PATTERN.matcher(line);
                while (yrMatcher.find()) {
                    year = yrMatcher.group();
                }
                educations.add(new ProfileDtos.EducationDto(
                        null,
                        line.length() > 250 ? line.substring(0, 250) : line,
                        degree,
                        null,
                        year,
                        null
                ));
                if (educations.size() >= 4) {
                    break;
                }
            }
        }
        return educations;
    }

    private List<ProfileDtos.ExperienceDto> extractExperiences(List<String> lines) {
        List<ProfileDtos.ExperienceDto> experiences = new ArrayList<>();
        boolean inExpSection = false;

        for (String line : lines) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (isSectionHeader(lower)) {
                inExpSection = lower.contains("experience") || lower.contains("internship") || lower.contains("employment");
                continue;
            }
            if (!inExpSection) {
                continue;
            }
            if (line.startsWith("-") || line.startsWith("•") || line.startsWith("*")) {
                if (!experiences.isEmpty()) {
                    ProfileDtos.ExperienceDto prev = experiences.get(experiences.size() - 1);
                    String combined = (prev.description() == null ? "" : prev.description() + " ")
                            + line.replaceFirst("^[-•*]\\s*", "");
                    experiences.set(experiences.size() - 1, new ProfileDtos.ExperienceDto(
                            null, prev.organization(), prev.roleTitle(), prev.duration(),
                            combined.trim(), prev.isInternship()
                    ));
                }
                continue;
            }

            if (line.length() >= 4 && line.length() <= 160) {
                String[] parts = line.split("\\s*[|\\-@]\\s*|\\s+at\\s+", 2);
                String role = parts[0].trim();
                String org = parts.length > 1 ? parts[1].trim() : "Organization (review & edit)";
                boolean isIntern = lower.contains("intern");
                String year = extractYearRange(line);
                experiences.add(new ProfileDtos.ExperienceDto(null, org, role, year, "", isIntern));
                if (experiences.size() >= 5) {
                    break;
                }
            }
        }
        return experiences;
    }

    private List<ProfileDtos.ProjectDto> extractProjects(List<String> lines) {
        List<ProfileDtos.ProjectDto> projects = new ArrayList<>();
        boolean inProjSection = false;

        for (String line : lines) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (isSectionHeader(lower)) {
                inProjSection = lower.contains("project");
                continue;
            }
            if (!inProjSection) {
                continue;
            }
            if (line.startsWith("-") || line.startsWith("•") || line.startsWith("*")) {
                if (!projects.isEmpty()) {
                    ProfileDtos.ProjectDto prev = projects.get(projects.size() - 1);
                    String desc = (prev.description() == null ? "" : prev.description() + " ")
                            + line.replaceFirst("^[-•*]\\s*", "");
                    projects.set(projects.size() - 1, new ProfileDtos.ProjectDto(
                            null, prev.title(), desc.trim(), prev.techStack(), prev.projectUrl()
                    ));
                }
                continue;
            }
            if (line.length() >= 3 && line.length() <= 140) {
                String[] parts = line.split("\\s*[|\\-:]\\s*", 2);
                String title = parts[0].trim();
                String tech = parts.length > 1 ? parts[1].trim() : null;
                projects.add(new ProfileDtos.ProjectDto(null, title, "", tech, null));
                if (projects.size() >= 5) {
                    break;
                }
            }
        }
        return projects;
    }

    private List<String> extractInterests(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        Set<String> interests = new LinkedHashSet<>();
        for (Map.Entry<String, String> entry : DOMAIN_KEYWORDS.entrySet()) {
            if (lower.contains(entry.getKey())) {
                interests.add(entry.getValue());
            }
        }
        return new ArrayList<>(interests);
    }

    private boolean isSectionHeader(String lowerLine) {
        if (lowerLine.length() > 45) {
            return false;
        }
        String clean = lowerLine.replaceAll("[:\\-\\s]+", " ").trim();
        return clean.equals("education")
                || clean.equals("academic background")
                || clean.equals("experience")
                || clean.equals("work experience")
                || clean.equals("internships")
                || clean.equals("projects")
                || clean.equals("personal projects")
                || clean.equals("skills")
                || clean.equals("technical skills")
                || clean.equals("achievements")
                || clean.equals("certifications")
                || clean.equals("summary");
    }

    private String extractYearRange(String line) {
        Matcher m = YEAR_PATTERN.matcher(line);
        List<String> years = new ArrayList<>();
        while (m.find()) {
            years.add(m.group());
        }
        if (years.size() >= 2) {
            return years.get(0) + " - " + years.get(1);
        }
        if (years.size() == 1) {
            return years.get(0);
        }
        return null;
    }
}
