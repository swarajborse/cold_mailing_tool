package com.founderreach.discovery;

import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.*;
import com.founderreach.exception.BadRequestException;
import com.founderreach.repository.FounderEmailRepository;
import com.founderreach.repository.FounderRepository;
import com.founderreach.repository.StartupRepository;
import com.founderreach.util.DomainUtil;
import com.founderreach.util.TextNormalizationUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CsvStartupImportService {

    private final StartupRepository startupRepository;
    private final FounderRepository founderRepository;
    private final FounderEmailRepository founderEmailRepository;

    @Transactional
    public StartupDtos.CsvImportResultDto importCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("CSV file must not be empty.");
        }
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        if (!fileName.endsWith(".csv")) {
            throw new BadRequestException("Only .csv files are supported for startup import.");
        }
        try (InputStream is = file.getInputStream()) {
            return importFromStream(is);
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read uploaded CSV: " + ex.getMessage());
        }
    }

    @Transactional
    public StartupDtos.CsvImportResultDto importFromStream(InputStream inputStream) {
        int processed = 0;
        int created = 0;
        int updated = 0;
        int foundersCreated = 0;
        List<String> warnings = new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .build();

        try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
             CSVParser parser = new CSVParser(reader, format)) {

            for (CSVRecord row : parser) {
                processed++;
                String name = getField(row, "name");
                String website = getField(row, "website");
                String description = getField(row, "description");
                String industry = getField(row, "industry");
                String location = getField(row, "location");

                if (name == null || website == null || description == null || industry == null || location == null) {
                    warnings.add("Row " + row.getRecordNumber() + " skipped: missing required fields (name, website, description, industry, location).");
                    continue;
                }

                Startup existing = startupRepository.findByNameIgnoreCase(name).orElse(null);
                boolean isNew = existing == null;
                Startup startup = isNew ? new Startup() : existing;

                startup.setName(name);
                startup.setSlug(DomainUtil.toSlug(name));
                startup.setDescription(description);
                startup.setWebsite(website);
                startup.setDomain(DomainUtil.extractDomain(website));
                startup.setIndustry(industry);
                startup.setLocation(location);
                startup.setStage(getField(row, "stage"));
                startup.setCompanySize(getField(row, "company_size"));
                startup.setCareersPage(getField(row, "careers_page"));
                startup.setLinkedinUrl(getField(row, "linkedin_url"));
                startup.setFundingInfo(getField(row, "funding_info"));
                startup.setPublicContactEmail(getField(row, "public_contact_email"));
                startup.setLastVerifiedDate(parseDateOrToday(getField(row, "last_verified_date")));

                // Upsert sources cleanly
                startup.getSources().clear();
                String rawSources = getField(row, "source_urls");
                if (rawSources != null) {
                    for (String sourceEntry : rawSources.split(";")) {
                        String trimmed = sourceEntry.trim();
                        if (trimmed.isEmpty()) continue;
                        String[] parts = trimmed.split("::", 2);
                        String label = parts.length == 2 ? parts[0].trim() : "Public Source";
                        String url = parts.length == 2 ? parts[1].trim() : parts[0].trim();
                        if (url.isBlank()) continue;

                        StartupSource source = new StartupSource();
                        source.setStartup(startup);
                        source.setSourceName(label);
                        source.setSourceUrl(url);
                        source.setSourceType(inferSourceType(label, url));
                        source.setVerifiedAt(startup.getLastVerifiedDate());
                        startup.getSources().add(source);
                    }
                }
                if (startup.getSources().isEmpty()) {
                    StartupSource fallbackSource = new StartupSource();
                    fallbackSource.setStartup(startup);
                    fallbackSource.setSourceName("Official Website");
                    fallbackSource.setSourceUrl(website);
                    fallbackSource.setSourceType("OFFICIAL_WEBSITE");
                    fallbackSource.setVerifiedAt(startup.getLastVerifiedDate());
                    startup.getSources().add(fallbackSource);
                }

                Startup savedStartup = startupRepository.save(startup);
                if (isNew) {
                    created++;
                } else {
                    updated++;
                }

                // Parse founders column ("Name::Role::Background::ProfileUrl;...") or simple "founder_name"
                String rawFounders = getField(row, "founders");
                List<FounderSpec> specs = parseFounders(rawFounders, row);
                for (FounderSpec spec : specs) {
                    if (spec.name() == null || spec.name().isBlank()) continue;
                    Founder founder = founderRepository.findByStartupIdAndNameIgnoreCase(savedStartup.getId(), spec.name())
                            .orElse(null);
                    if (founder == null) {
                        founder = new Founder();
                        founder.setStartup(savedStartup);
                        founder.setName(spec.name());
                        foundersCreated++;
                    }
                    founder.setRole(spec.role());
                    founder.setBackground(spec.background());
                    founder.setPublicProfileUrl(spec.profileUrl());
                    founder.setSourceUrl(savedStartup.getWebsite());
                    founder.setLastVerifiedDate(savedStartup.getLastVerifiedDate());
                    Founder savedFounder = founderRepository.save(founder);

                    // Attach publicly published company contact email ONLY when genuinely present in CSV
                    if (savedStartup.getPublicContactEmail() != null && !savedStartup.getPublicContactEmail().isBlank()) {
                        String pubEmail = savedStartup.getPublicContactEmail().trim().toLowerCase(Locale.ROOT);
                        if (founderEmailRepository.findByFounderIdAndEmailIgnoreCase(savedFounder.getId(), pubEmail).isEmpty()) {
                            FounderEmail fe = new FounderEmail();
                            fe.setFounder(savedFounder);
                            fe.setEmail(pubEmail);
                            fe.setContactType(EmailContactType.COMPANY_PUBLIC);
                            fe.setSourceUrl(savedStartup.getWebsite());
                            fe.setDiscoveryMethod(DiscoveryMethod.OFFICIAL_CONTACT_PAGE);
                            fe.setVerificationStatus(VerificationStatus.PUBLICLY_PUBLISHED);
                            fe.setConfidenceLevel(ConfidenceLevel.HIGH);
                            fe.setNotes("Official company contact/careers email published on company website (not a private founder inbox).");
                            fe.setLastCheckedAt(Instant.now());
                            founderEmailRepository.save(fe);
                        }
                    }
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("Invalid CSV format: " + ex.getMessage());
        }

        return new StartupDtos.CsvImportResultDto(processed, created, updated, foundersCreated, warnings);
    }

    private List<FounderSpec> parseFounders(String rawFounders, CSVRecord row) {
        List<FounderSpec> list = new ArrayList<>();
        if (rawFounders != null && !rawFounders.isBlank()) {
            for (String entry : rawFounders.split(";")) {
                String trimmed = entry.trim();
                if (trimmed.isEmpty()) continue;
                String[] parts = trimmed.split("::", -1);
                String fName = parts.length >= 1 ? TextNormalizationUtil.nullIfBlank(parts[0]) : null;
                String fRole = parts.length >= 2 ? TextNormalizationUtil.nullIfBlank(parts[1]) : null;
                String fBg = parts.length >= 3 ? TextNormalizationUtil.nullIfBlank(parts[2]) : null;
                String fUrl = parts.length >= 4 ? TextNormalizationUtil.nullIfBlank(parts[3]) : null;
                list.add(new FounderSpec(fName, fRole, fBg, fUrl));
            }
        } else {
            String singleName = getField(row, "founder_name");
            if (singleName != null) {
                list.add(new FounderSpec(
                        singleName,
                        getField(row, "founder_role"),
                        getField(row, "founder_background"),
                        getField(row, "founder_profile_url")
                ));
            }
        }
        return list;
    }

    private String getField(CSVRecord row, String header) {
        if (!row.isMapped(header)) {
            return null;
        }
        return TextNormalizationUtil.nullIfBlank(row.get(header));
    }

    private LocalDate parseDateOrToday(String raw) {
        if (raw == null || raw.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (Exception ex) {
            return LocalDate.now();
        }
    }

    private String inferSourceType(String label, String url) {
        String lower = (label + " " + url).toLowerCase(Locale.ROOT);
        if (lower.contains("ycombinator") || lower.contains("workatastartup")) return "YC_DIRECTORY";
        if (lower.contains("linkedin")) return "LINKEDIN_COMPANY";
        if (lower.contains("career") || lower.contains("ashby") || lower.contains("zohorecruit")) return "CAREERS_PAGE";
        return "OFFICIAL_WEBSITE";
    }

    private record FounderSpec(String name, String role, String background, String profileUrl) {
    }
}
