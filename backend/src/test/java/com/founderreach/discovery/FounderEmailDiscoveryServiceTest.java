package com.founderreach.discovery;

import com.founderreach.dto.FounderDtos;
import com.founderreach.entity.*;
import com.founderreach.mapper.FounderMapper;
import com.founderreach.repository.FounderEmailRepository;
import com.founderreach.repository.FounderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FounderEmailDiscoveryServiceTest {

    @Mock
    private FounderRepository founderRepository;
    @Mock
    private FounderEmailRepository founderEmailRepository;
    @Mock
    private DnsMxLookupService dnsMxLookupService;

    private final FounderMapper founderMapper = new FounderMapper();

    @Test
    void verifyDomainMarksMxValidWithExplicitUnverifiedMailboxDisclaimer() {
        FounderEmailDiscoveryService service = new FounderEmailDiscoveryService(
                founderRepository, founderEmailRepository, dnsMxLookupService, founderMapper
        );

        Startup startup = new Startup();
        startup.setId(1L);
        startup.setName("SigNoz");
        startup.setWebsite("https://signoz.io");
        startup.setDomain("signoz.io");

        Founder founder = new Founder();
        founder.setId(10L);
        founder.setName("Pranay Prateek");
        founder.setStartup(startup);

        when(founderRepository.findById(10L)).thenReturn(Optional.of(founder));
        when(dnsMxLookupService.lookupDomain("signoz.io"))
                .thenReturn(new DnsMxLookupService.DnsCheckResult(true, true, List.of("1 aspmx.l.google.com."), null));

        FounderDtos.DomainVerificationResponse res = service.verifyFounderDomain(10L);

        assertThat(res.mxFound()).isTrue();
        assertThat(res.resultingStatus()).isEqualTo(VerificationStatus.MX_VALID);
        assertThat(res.unverifiedPatternCandidates()).contains("pranay@signoz.io", "pranay.prateek@signoz.io");
        assertThat(res.disclaimer()).contains("NOT that any specific founder mailbox exists");
    }

    @Test
    void rejectsPubliclyPublishedClaimWhenNoSourceUrlProvided() {
        FounderEmailDiscoveryService service = new FounderEmailDiscoveryService(
                founderRepository, founderEmailRepository, dnsMxLookupService, founderMapper
        );

        Founder founder = new Founder();
        founder.setId(10L);
        when(founderRepository.findById(10L)).thenReturn(Optional.of(founder));
        when(founderEmailRepository.findByFounderIdAndEmailIgnoreCase(10L, "guess@signoz.io"))
                .thenReturn(Optional.empty());
        when(founderEmailRepository.save(any(FounderEmail.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        FounderDtos.CreateFounderEmailRequest req = new FounderDtos.CreateFounderEmailRequest(
                "guess@signoz.io",
                EmailContactType.FOUNDER_DIRECT,
                "",
                DiscoveryMethod.MANUAL_ENTRY,
                VerificationStatus.PUBLICLY_PUBLISHED,
                "Added manually",
                false
        );

        FounderDtos.FounderEmailDto saved = service.addFounderEmail(10L, req);

        assertThat(saved.verificationStatus()).isEqualTo(VerificationStatus.INFERRED_UNVERIFIED);
        assertThat(saved.confidenceLevel()).isEqualTo(ConfidenceLevel.UNVERIFIED);
    }
}
