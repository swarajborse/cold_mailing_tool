package com.founderreach.email;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.founderreach.dto.EmailDtos;
import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.*;
import com.founderreach.exception.BadRequestException;
import com.founderreach.exception.ResourceNotFoundException;
import com.founderreach.mapper.EmailDraftMapper;
import com.founderreach.mapper.FounderMapper;
import com.founderreach.matching.MatchingEngineService;
import com.founderreach.repository.*;
import com.founderreach.util.WordCountUtil;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EmailOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(EmailOrchestrationService.class);

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final StartupRepository startupRepository;
    private final FounderRepository founderRepository;
    private final EmailDraftRepository emailDraftRepository;
    private final MatchingEngineService matchingEngineService;
    private final RuleBasedEmailGenerationService ruleBasedService;
    private final OllamaEmailGenerationService ollamaService;
    private final EmailGroundingValidator groundingValidator;
    private final EmailDispatchService dispatchService;
    private final EmailDraftMapper draftMapper;
    private final FounderMapper founderMapper;
    private final ObjectMapper objectMapper;

    @Transactional
    public EmailDtos.EmailDraftResponse generateAndSaveDraft(Long userId, EmailDtos.GenerateEmailRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BadRequestException("Please complete your profile before generating emails."));
        Startup startup = startupRepository.findById(request.startupId())
                .orElseThrow(() -> new ResourceNotFoundException("Startup not found with id: " + request.startupId()));
        Founder founder = founderRepository.findById(request.founderId())
                .orElseThrow(() -> new ResourceNotFoundException("Founder not found with id: " + request.founderId()));

        if (!founder.getStartup().getId().equals(startup.getId())) {
            throw new BadRequestException("Founder does not belong to the selected startup.");
        }

        StartupDtos.MatchBreakdownDto match = matchingEngineService.scoreMatch(profile, startup);
        EmailGenerationContext ctx = new EmailGenerationContext(
                profile,
                startup,
                founder,
                match,
                request.purpose() != null ? request.purpose() : OutreachPurpose.EXPLORING_OPPORTUNITIES,
                request.customFocusNote()
        );

        GeneratedEmailResult generated;
        String fallbackNote = null;

        if (Boolean.TRUE.equals(request.preferOllama()) && ollamaService.isAvailable()) {
            try {
                GeneratedEmailResult llmResult = ollamaService.generate(ctx);
                EmailGroundingValidator.ValidationResult llmValidation =
                        groundingValidator.validate(llmResult.subject(), llmResult.body(), ctx);
                if (llmValidation.groundingVerified()) {
                    generated = llmResult;
                } else {
                    log.warn("Ollama draft failed grounding validation ({}); falling back to rule-based generator.",
                            llmValidation.notes());
                    generated = ruleBasedService.generate(ctx);
                    fallbackNote = "Ollama output failed grounding guard (" + llmValidation.notes() + "); used verified deterministic fallback.";
                }
            } catch (Exception ex) {
                log.warn("Ollama email generation failed ({}); falling back to rule-based generator.", ex.getMessage());
                generated = ruleBasedService.generate(ctx);
                fallbackNote = "Ollama unavailable (" + ex.getMessage() + "); used verified deterministic fallback.";
            }
        } else {
            generated = ruleBasedService.generate(ctx);
            if (Boolean.TRUE.equals(request.preferOllama())) {
                fallbackNote = "Local Ollama not enabled/reachable; generated via verified deterministic rule-based engine.";
            }
        }

        EmailGroundingValidator.ValidationResult validated =
                groundingValidator.validate(generated.subject(), generated.body(), ctx);

        EmailDraft draft = new EmailDraft();
        draft.setUser(user);
        draft.setStartup(startup);
        draft.setFounder(founder);
        draft.setFounderEmail(founderMapper.selectPrimaryEmail(founder.getEmails()));
        draft.setSubject(validated.cleanedSubject());
        draft.setBody(validated.cleanedBody());
        draft.setWordCount(validated.wordCount());
        draft.setGenerationMode(generated.generationMode());
        draft.setModelName(generated.modelName());
        draft.setGroundingVerified(validated.groundingVerified());
        draft.setGroundingNotes(fallbackNote != null ? fallbackNote + " " + validated.notes() : validated.notes());
        draft.setPersonalizationSignals(String.join(" || ", generated.personalizationSignals()));
        draft.setGenerationInputsSnapshot(serializeInputsSnapshot(ctx));
        draft.setStatus(EmailDraftStatus.DRAFT);

        EmailDraft saved = emailDraftRepository.save(draft);
        return draftMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EmailDtos.EmailDraftResponse> listUserDrafts(Long userId) {
        return emailDraftRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(draftMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmailDtos.EmailDraftResponse getUserDraft(Long userId, Long draftId) {
        EmailDraft draft = emailDraftRepository.findByIdAndUserId(draftId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Email draft not found with id: " + draftId));
        return draftMapper.toResponse(draft);
    }

    @Transactional
    public EmailDtos.EmailDraftResponse updateUserDraft(Long userId, Long draftId, EmailDtos.UpdateEmailDraftRequest request) {
        EmailDraft draft = emailDraftRepository.findByIdAndUserId(draftId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Email draft not found with id: " + draftId));

        UserProfile profile = profileRepository.findByUserId(userId).orElse(null);
        EmailGenerationContext ctx = new EmailGenerationContext(
                profile, draft.getStartup(), draft.getFounder(), null, OutreachPurpose.EXPLORING_OPPORTUNITIES, null
        );
        EmailGroundingValidator.ValidationResult validation =
                groundingValidator.validate(request.subject(), request.body(), ctx);

        draft.setSubject(request.subject().trim());
        draft.setBody(request.body().trim());
        draft.setWordCount(WordCountUtil.countWords(draft.getBody()));
        draft.setGroundingVerified(validation.groundingVerified());
        draft.setGroundingNotes("Manually edited. " + validation.notes());
        if (request.status() != null && request.status() != EmailDraftStatus.TEST_SENT) {
            draft.setStatus(request.status());
        }

        return draftMapper.toResponse(emailDraftRepository.save(draft));
    }

    @Transactional
    public EmailDtos.TestSendResponse testSendDraft(Long userId, Long draftId, EmailDtos.TestSendRequest request) {
        EmailDraft draft = emailDraftRepository.findByIdAndUserId(draftId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Email draft not found with id: " + draftId));
        String recipient = request != null ? request.recipientEmail() : null;
        return dispatchService.sendTestEmail(draft, recipient);
    }

    private String serializeInputsSnapshot(EmailGenerationContext ctx) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "userName", ctx.profile().getFullName(),
                    "startupName", ctx.startup().getName(),
                    "startupIndustry", ctx.startup().getIndustry(),
                    "founderName", ctx.founder().getName(),
                    "purpose", ctx.purpose().name(),
                    "matchScore", ctx.match() != null ? ctx.match().overallScore() : 0
            ));
        } catch (Exception ex) {
            return "{}";
        }
    }
}
