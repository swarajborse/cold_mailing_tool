package com.founderreach.email;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.founderreach.dto.EmailDtos;
import com.founderreach.entity.*;
import com.founderreach.mapper.EmailDraftMapper;
import com.founderreach.mapper.FounderMapper;
import com.founderreach.matching.MatchingEngineService;
import com.founderreach.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailOrchestrationFallbackTest {

    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository profileRepository;
    @Mock private StartupRepository startupRepository;
    @Mock private FounderRepository founderRepository;
    @Mock private EmailDraftRepository emailDraftRepository;
    @Mock private MatchingEngineService matchingEngineService;
    @Mock private OllamaEmailGenerationService ollamaService;
    @Mock private EmailDispatchService dispatchService;

    @Test
    void fallsBackToDeterministicGeneratorWhenOllamaFailsOrTimesOut() {
        RuleBasedEmailGenerationService ruleBased = new RuleBasedEmailGenerationService();
        EmailGroundingValidator validator = new EmailGroundingValidator();
        FounderMapper founderMapper = new FounderMapper();
        EmailDraftMapper mapper = new EmailDraftMapper(founderMapper);

        EmailOrchestrationService service = new EmailOrchestrationService(
                userRepository, profileRepository, startupRepository, founderRepository,
                emailDraftRepository, matchingEngineService, ruleBased, ollamaService,
                validator, dispatchService, mapper, founderMapper, new ObjectMapper()
        );

        User user = new User();
        user.setId(1L);
        user.setFullName("Riya Sharma");
        user.setEmail("riya@example.com");

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setFullName("Riya Sharma");
        profile.setEmail("riya@example.com");
        Skill sk = new Skill();
        sk.setName("Java");
        profile.getSkills().add(sk);

        Startup startup = new Startup();
        startup.setId(5L);
        startup.setName("Setu");
        startup.setWebsite("https://setu.co");
        startup.setIndustry("Fintech Infrastructure");
        startup.setDescription("India Stack fintech API infrastructure for UPI and Account Aggregator.");

        Founder founder = new Founder();
        founder.setId(9L);
        founder.setStartup(startup);
        founder.setName("Sahil Kini");
        founder.setRole("Co-Founder");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(startupRepository.findById(5L)).thenReturn(Optional.of(startup));
        when(founderRepository.findById(9L)).thenReturn(Optional.of(founder));
        when(ollamaService.isAvailable()).thenReturn(true);
        when(ollamaService.generate(any())).thenThrow(new RuntimeException("Connection refused"));
        when(emailDraftRepository.save(any(EmailDraft.class))).thenAnswer(inv -> {
            EmailDraft d = inv.getArgument(0);
            d.setId(100L);
            return d;
        });

        EmailDtos.EmailDraftResponse resp = service.generateAndSaveDraft(
                1L, new EmailDtos.GenerateEmailRequest(5L, 9L, OutreachPurpose.PRODUCT_CHAT, true, null)
        );

        assertThat(resp.generationMode()).isEqualTo(GenerationMode.RULE_BASED);
        assertThat(resp.groundingVerified()).isTrue();
        assertThat(resp.groundingNotes()).contains("Ollama unavailable");
    }
}
