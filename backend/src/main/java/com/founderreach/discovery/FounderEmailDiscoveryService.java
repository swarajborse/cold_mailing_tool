package com.founderreach.discovery;

import com.founderreach.dto.FounderDtos;
import com.founderreach.entity.*;
import com.founderreach.exception.BadRequestException;
import com.founderreach.exception.ResourceNotFoundException;
import com.founderreach.mapper.FounderMapper;
import com.founderreach.repository.FounderEmailRepository;
import com.founderreach.repository.FounderRepository;
import com.founderreach.util.DomainUtil;
import com.founderreach.util.TextNormalizationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class FounderEmailDiscoveryService {

    private final FounderRepository founderRepository;
    private final FounderEmailRepository founderEmailRepository;
    private final DnsMxLookupService dnsMxLookupService;
    private final FounderMapper founderMapper;

    @Transactional(readOnly = true)
    public FounderDtos.DomainVerificationResponse verifyFounderDomain(Long founderId) {
        Founder founder = founderRepository.findById(founderId)
                .orElseThrow(() -> new ResourceNotFoundException("Founder not found with id: " + founderId));

        String domain = founder.getStartup().getDomain();
        if (domain == null || domain.isBlank()) {
            domain = DomainUtil.extractDomain(founder.getStartup().getWebsite());
        }
        if (domain == null || domain.isBlank()) {
            throw new BadRequestException("Startup does not have a valid domain for DNS verification.");
        }

        DnsMxLookupService.DnsCheckResult dnsResult = dnsMxLookupService.lookupDomain(domain);
        VerificationStatus resultingStatus;
        if (dnsResult.mxFound()) {
            resultingStatus = VerificationStatus.MX_VALID;
        } else if (dnsResult.domainResolved()) {
            resultingStatus = VerificationStatus.DOMAIN_VALID;
        } else {
            resultingStatus = VerificationStatus.UNKNOWN;
        }

        List<String> patternCandidates = generateUnverifiedPatterns(founder.getName(), domain);
        String disclaimer = dnsResult.mxFound()
                ? "MX records confirm the domain accepts mail, NOT that any specific founder mailbox exists. Pattern candidates are INFERRED_UNVERIFIED and never stored as verified."
                : "No MX records could be verified (" + (dnsResult.errorNote() != null ? dnsResult.errorNote() : "DNS did not return MX") + "). Treat any pattern candidates strictly as unverified guesses.";

        return new FounderDtos.DomainVerificationResponse(
                domain,
                dnsResult.domainResolved(),
                dnsResult.mxFound(),
                dnsResult.mxRecords(),
                resultingStatus,
                patternCandidates,
                disclaimer,
                Instant.now()
        );
    }

    @Transactional
    public FounderDtos.FounderEmailDto addFounderEmail(Long founderId, FounderDtos.CreateFounderEmailRequest request) {
        Founder founder = founderRepository.findById(founderId)
                .orElseThrow(() -> new ResourceNotFoundException("Founder not found with id: " + founderId));

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        FounderEmail existing = founderEmailRepository.findByFounderIdAndEmailIgnoreCase(founderId, normalizedEmail)
                .orElse(null);
        FounderEmail record = existing != null ? existing : new FounderEmail();
        record.setFounder(founder);
        record.setEmail(normalizedEmail);
        record.setContactType(request.contactType());
        record.setSourceUrl(TextNormalizationUtil.nullIfBlank(request.sourceUrl()));
        record.setDiscoveryMethod(request.discoveryMethod());
        record.setNotes(TextNormalizationUtil.nullIfBlank(request.notes()));
        record.setLastCheckedAt(Instant.now());

        VerificationStatus status = request.verificationStatus();
        if (request.runMxCheck()) {
            String domain = DomainUtil.extractDomainFromEmail(normalizedEmail);
            DnsMxLookupService.DnsCheckResult dnsResult = dnsMxLookupService.lookupDomain(domain);
            if (!dnsResult.mxRecords().isEmpty()) {
                record.setMxRecords(String.join("; ", dnsResult.mxRecords()));
            }
            if (status != VerificationStatus.PUBLICLY_PUBLISHED) {
                if (dnsResult.mxFound()) {
                    status = VerificationStatus.MX_VALID;
                } else if (dnsResult.domainResolved()) {
                    status = VerificationStatus.DOMAIN_VALID;
                }
            }
        }

        // Enforce strict honesty rule: PUBLICLY_PUBLISHED requires a source URL
        if (status == VerificationStatus.PUBLICLY_PUBLISHED && (record.getSourceUrl() == null || record.getSourceUrl().isBlank())) {
            status = VerificationStatus.INFERRED_UNVERIFIED;
            String existingNotes = record.getNotes() != null ? record.getNotes() + " " : "";
            record.setNotes(existingNotes + "[Downgraded from PUBLICLY_PUBLISHED because no public source URL was provided.]");
        }

        record.setVerificationStatus(status);
        record.setConfidenceLevel(deriveConfidence(status));
        FounderEmail saved = founderEmailRepository.save(record);
        return founderMapper.toEmailDto(saved);
    }

    @Transactional
    public FounderDtos.FounderEmailDto updateFounderEmail(Long emailId, FounderDtos.UpdateFounderEmailRequest request) {
        FounderEmail record = founderEmailRepository.findById(emailId)
                .orElseThrow(() -> new ResourceNotFoundException("Founder email record not found with id: " + emailId));

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        record.setEmail(normalizedEmail);
        record.setSourceUrl(TextNormalizationUtil.nullIfBlank(request.sourceUrl()));
        record.setNotes(TextNormalizationUtil.nullIfBlank(request.notes()));
        record.setLastCheckedAt(Instant.now());

        VerificationStatus status = request.verificationStatus();
        if (request.runMxCheck()) {
            String domain = DomainUtil.extractDomainFromEmail(normalizedEmail);
            DnsMxLookupService.DnsCheckResult dnsResult = dnsMxLookupService.lookupDomain(domain);
            if (!dnsResult.mxRecords().isEmpty()) {
                record.setMxRecords(String.join("; ", dnsResult.mxRecords()));
            }
            if (status != VerificationStatus.PUBLICLY_PUBLISHED) {
                if (dnsResult.mxFound()) {
                    status = VerificationStatus.MX_VALID;
                } else if (dnsResult.domainResolved()) {
                    status = VerificationStatus.DOMAIN_VALID;
                }
            }
        }

        if (status == VerificationStatus.PUBLICLY_PUBLISHED && (record.getSourceUrl() == null || record.getSourceUrl().isBlank())) {
            status = VerificationStatus.INFERRED_UNVERIFIED;
        }

        record.setVerificationStatus(status);
        record.setConfidenceLevel(deriveConfidence(status));
        FounderEmail saved = founderEmailRepository.save(record);
        return founderMapper.toEmailDto(saved);
    }

    private ConfidenceLevel deriveConfidence(VerificationStatus status) {
        return switch (status) {
            case PUBLICLY_PUBLISHED -> ConfidenceLevel.HIGH;
            case MX_VALID -> ConfidenceLevel.MEDIUM;
            case DOMAIN_VALID -> ConfidenceLevel.LOW;
            case INFERRED_UNVERIFIED, UNKNOWN -> ConfidenceLevel.UNVERIFIED;
        };
    }

    private List<String> generateUnverifiedPatterns(String founderName, String domain) {
        if (founderName == null || founderName.isBlank() || domain == null || domain.isBlank()) {
            return List.of();
        }
        String cleaned = founderName.replaceAll("^(Dr\\.|Mr\\.|Ms\\.)\\s+", "").trim().toLowerCase(Locale.ROOT);
        String[] tokens = cleaned.replaceAll("[^a-z\\s]", "").trim().split("\\s+");
        if (tokens.length == 0 || tokens[0].isEmpty()) {
            return List.of();
        }
        List<String> patterns = new ArrayList<>();
        String first = tokens[0];
        patterns.add(first + "@" + domain);
        if (tokens.length >= 2) {
            String last = tokens[tokens.length - 1];
            patterns.add(first + "." + last + "@" + domain);
            patterns.add(first.charAt(0) + last + "@" + domain);
        }
        return patterns;
    }
}
