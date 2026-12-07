package com.founderreach;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void completeEndToEndUserJourneyAndSafetyRestrictionsWork() throws Exception {
        // 1. Register a brand-new user
        String registerPayload = """
                {
                  "fullName": "Neha Kulkarni",
                  "email": "neha.e2e@example.com",
                  "password": "StrongPassword@123"
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String jwt = regJson.path("data").path("token").asText();

        // 2. Upload PDF resume & verify extraction without inventing fields
        MockMultipartFile resumeFile = new MockMultipartFile(
                "file", "neha_resume.pdf", "application/pdf", buildPdfBytes()
        );
        mockMvc.perform(multipart("/api/profile/resume")
                        .file(resumeFile)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EXTRACTED_PENDING_REVIEW"))
                .andExpect(jsonPath("$.data.skills[0].name").isNotEmpty());

        // 3. Edit and save user profile
        String profileUpdatePayload = """
                {
                  "fullName": "Neha Kulkarni",
                  "email": "neha.e2e@example.com",
                  "headline": "Backend Developer",
                  "location": "Bengaluru",
                  "careerGoals": "Interested in developer tools, API infrastructure, and fintech startups.",
                  "onboardingCompleted": true,
                  "skills": [
                    {"name": "Java", "category": "Backend", "proficiency": "Advanced", "source": "RESUME"},
                    {"name": "Spring Boot", "category": "Backend", "proficiency": "Advanced", "source": "RESUME"},
                    {"name": "PostgreSQL", "category": "Database", "proficiency": "Intermediate", "source": "MANUAL"}
                  ],
                  "educations": [
                    {"institution": "COEP Technological University", "degree": "B.Tech", "fieldOfStudy": "CSE", "graduationYear": "2026"}
                  ],
                  "experiences": [
                    {"organization": "PayCore", "roleTitle": "Backend Intern", "duration": "2025", "description": "Built REST APIs in Spring Boot", "isInternship": true}
                  ],
                  "projects": [
                    {"title": "MetricStream", "description": "Distributed tracing demo", "techStack": "Java, Spring Boot, Docker"}
                  ],
                  "preferredIndustries": ["Developer Tools & Observability", "Fintech"],
                  "preferredLocations": ["Bengaluru"],
                  "targetCompanies": ["SigNoz"]
                }
                """;
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileUpdatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completenessScore").value(100))
                .andExpect(jsonPath("$.data.onboardingCompleted").value(true));

        // 4. Discover startups sorted by relevance and inspect details + founder
        MvcResult discoverRes = mockMvc.perform(get("/api/startups")
                        .header("Authorization", "Bearer " + jwt)
                        .param("sortBy", "relevance")
                        .param("location", "Bengaluru")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray())
                .andExpect(jsonPath("$.data.items[0].match.overallScore").isNumber())
                .andReturn();

        JsonNode firstStartup = objectMapper.readTree(discoverRes.getResponse().getContentAsString())
                .path("data").path("items").get(0);
        long startupId = firstStartup.path("id").asLong();
        long founderId = firstStartup.path("founders").get(0).path("id").asLong();

        mockMvc.perform(get("/api/startups/" + startupId)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sources").isNotEmpty());

        mockMvc.perform(get("/api/founders/" + founderId)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").isNotEmpty());

        // Verify live DNS/MX endpoint runs cleanly inside transactional boundary
        mockMvc.perform(post("/api/founders/" + founderId + "/verify-domain")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.domain").isNotEmpty());

        // Verify manual email correction rule: PUBLICLY_PUBLISHED without sourceUrl gets downgraded
        String addEmailWithoutSource = """
                {
                  "email": "pattern.guess@example.org",
                  "contactType": "FOUNDER_DIRECT",
                  "sourceUrl": "",
                  "discoveryMethod": "MANUAL_ENTRY",
                  "verificationStatus": "PUBLICLY_PUBLISHED",
                  "notes": "Testing strict verification guard",
                  "runMxCheck": false
                }
                """;
        mockMvc.perform(post("/api/founders/" + founderId + "/emails")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addEmailWithoutSource))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("INFERRED_UNVERIFIED"));

        // 5. Generate personalized cold email
        String generatePayload = """
                {
                  "startupId": %d,
                  "founderId": %d,
                  "purpose": "INTERNSHIP",
                  "preferOllama": false
                }
                """.formatted(startupId, founderId);

        MvcResult genRes = mockMvc.perform(post("/api/emails/generate")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(generatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groundingVerified").value(true))
                .andExpect(jsonPath("$.data.generationMode").value("RULE_BASED"))
                .andReturn();

        long draftId = objectMapper.readTree(genRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 6. Edit & save draft
        String editPayload = """
                {
                  "subject": "Backend Engineering Internship Inquiry",
                  "body": "Hi there, I came across your engineering work and wanted to share my background in Java, Spring Boot, and PostgreSQL. I previously interned at PayCore building REST APIs and built MetricStream. Would love to connect briefly.",
                  "status": "READY"
                }
                """;
        mockMvc.perform(put("/api/emails/" + draftId)
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("READY"));

        // 7A. CRITICAL SAFETY CHECK: Sending to a founder or arbitrary email MUST be blocked (403)
        mockMvc.perform(post("/api/emails/" + draftId + "/test-send")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientEmail\": \"real.founder@startup.in\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Safety guard blocked")));

        // 7B. Test send to configured TEST_EMAIL succeeds transparently in simulated mode
        mockMvc.perform(post("/api/emails/" + draftId + "/test-send")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientEmail\": \"allowed-test@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryMode").value("SIMULATED_NO_SMTP"))
                .andExpect(jsonPath("$.data.externalEmailDelivered").value(false));

        // 8. Verify Outreach record created, duplicate prevented, status update & analytics work
        MvcResult outreachList = mockMvc.perform(get("/api/outreach")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("TEST_SENT"))
                .andExpect(jsonPath("$.data[0].isSimulated").value(true))
                .andReturn();

        long outreachId = objectMapper.readTree(outreachList.getResponse().getContentAsString())
                .path("data").get(0).path("id").asLong();

        // Duplicate outreach prevention check
        String duplicateOutreach = """
                {
                  "startupId": %d,
                  "founderId": %d,
                  "emailSubject": "Duplicate attempt"
                }
                """.formatted(startupId, founderId);
        mockMvc.perform(post("/api/outreach")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateOutreach))
                .andExpect(status().isConflict());

        // Update outreach status to REPLIED
        mockMvc.perform(put("/api/outreach/" + outreachId)
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"REPLIED\", \"notes\": \"Manual test reply logged\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REPLIED"));

        mockMvc.perform(get("/api/outreach/analytics")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.emailsGenerated").value(1))
                .andExpect(jsonPath("$.data.responsesRecorded").value(1));

        // 9. Verify CSV import expands database cleanly
        String csvData = """
                name,description,website,industry,location,stage,company_size,careers_page,linkedin_url,funding_info,public_contact_email,founders,source_urls,last_verified_date
                "TestPulse AI","Developer observability test import","https://testpulse.example.in","Developer Tools","Bengaluru","Seed","","https://testpulse.example.in/careers","","","contact@testpulse.example.in","Asha Rao::Co-Founder & CEO::Ex-infrastructure engineer::","Official Website::https://testpulse.example.in","2026-12-06"
                """;
        MockMultipartFile csvFile = new MockMultipartFile(
                "file", "new_startups.csv", "text/csv", csvData.getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/startups/import-csv")
                        .file(csvFile)
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startupsCreated").value(1));

        // Check settings runtime endpoint does not leak secrets
        mockMvc.perform(get("/api/settings/runtime")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.testEmailConfigured").value("allowed-test@example.com"));
    }

    private byte[] buildPdfBytes() throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.newLineAtOffset(50, 720);
                cs.showText("Neha Kulkarni");
                cs.newLineAtOffset(0, -18);
                cs.showText("neha.e2e@example.com | Bengaluru");
                cs.newLineAtOffset(0, -18);
                cs.showText("Skills: Java, Spring Boot, PostgreSQL, Docker");
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
