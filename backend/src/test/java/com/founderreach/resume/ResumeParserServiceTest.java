package com.founderreach.resume;

import com.founderreach.dto.ProfileDtos;
import com.founderreach.entity.ResumeParseStatus;
import com.founderreach.exception.BadRequestException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResumeParserServiceTest {

    private final ResumeParserService parserService = new ResumeParserService();

    @Test
    void extractsStructuredDataFromValidPdfWithoutFabrication() throws Exception {
        byte[] pdfBytes = createSamplePdf(
                "Riya Sharma",
                "riya.sharma@example.com | Bengaluru",
                "Education",
                "B.Tech Computer Science, NIT Surathkal 2026",
                "Skills",
                "Java, Spring Boot, PostgreSQL, React, Docker",
                "Experience",
                "Software Intern at FinStack (2025)",
                "- Built payment reconciliation APIs using Spring Boot",
                "Projects",
                "LedgerFlow - Fintech ledger tracker"
        );

        MockMultipartFile file = new MockMultipartFile(
                "file", "riya_resume.pdf", "application/pdf", pdfBytes
        );

        ResumeParserService.ParsedResume result = parserService.parseResume(file);
        ProfileDtos.ResumeExtractionResponse ext = result.extraction();

        assertThat(ext.status()).isEqualTo(ResumeParseStatus.EXTRACTED_PENDING_REVIEW);
        assertThat(ext.fullName()).isEqualTo("Riya Sharma");
        assertThat(ext.email()).isEqualTo("riya.sharma@example.com");
        assertThat(ext.location()).isEqualTo("Bengaluru");
        assertThat(ext.skills()).extracting(ProfileDtos.SkillDto::name)
                .contains("Java", "Spring Boot", "PostgreSQL", "React", "Docker");
        assertThat(ext.educations()).isNotEmpty();
        assertThat(ext.experiences()).isNotEmpty();
        assertThat(ext.projects()).isNotEmpty();
    }

    @Test
    void extractsStructuredDataFromValidDocx() throws Exception {
        byte[] docxBytes = createSampleDocx(
                "Kabir Verma",
                "kabir@example.com | Hyderabad",
                "Skills: Python, FastAPI, LLM, PyTorch, PostgreSQL",
                "Education: B.Tech AI, IIIT Hyderabad 2026"
        );

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "kabir.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docxBytes
        );

        ResumeParserService.ParsedResume result = parserService.parseResume(file);

        assertThat(result.extraction().status()).isEqualTo(ResumeParseStatus.EXTRACTED_PENDING_REVIEW);
        assertThat(result.extraction().email()).isEqualTo("kabir@example.com");
        assertThat(result.extraction().location()).isEqualTo("Hyderabad");
        assertThat(result.extraction().skills()).extracting(ProfileDtos.SkillDto::name)
                .contains("Python", "FastAPI", "LLM", "PyTorch", "PostgreSQL");
    }

    @Test
    void rejectsUnsupportedExtensionAndSpoofedPdfBytes() {
        MockMultipartFile exeFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "MZ...".getBytes(StandardCharsets.UTF_8)
        );
        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not-a-pdf".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> parserService.parseResume(exeFile))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only PDF (.pdf) and Word (.docx)");

        assertThatThrownBy(() -> parserService.parseResume(fakePdf))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid PDF file signature");
    }

    @Test
    void stripsNulBytesAndControlCharactersForPostgresUtf8Safety() {
        String dirtyResume = "Arjun\u0000 Mehta\nSkills: Java\u0000, Spring Boot\u0007, PostgreSQL\nBengaluru";
        ResumeParserService.ParsedResume parsed = parserService.parsePlainTextForTesting("resume\u0000.pdf", dirtyResume);

        assertThat(parsed.rawText()).doesNotContain("\u0000").doesNotContain("\u0007");
        assertThat(parsed.extraction().fileName()).isEqualTo("resume.pdf");
        assertThat(parsed.extraction().fullName()).isEqualTo("Arjun Mehta");
        assertThat(parsed.extraction().skills()).extracting(ProfileDtos.SkillDto::name)
                .contains("Java", "Spring Boot", "PostgreSQL");
    }

    private byte[] createSamplePdf(String... lines) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.newLineAtOffset(50, 740);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLineAtOffset(0, -18);
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createSampleDocx(String... lines) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (String line : lines) {
                XWPFParagraph p = doc.createParagraph();
                p.createRun().setText(line);
            }
            doc.write(out);
            return out.toByteArray();
        }
    }
}
