package com.founderreach.outreach;

import com.founderreach.dto.OutreachDtos;
import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.OutreachRecord;
import com.founderreach.entity.OutreachStatus;
import com.founderreach.entity.Startup;
import com.founderreach.entity.UserProfile;
import com.founderreach.matching.MatchingEngineService;
import com.founderreach.repository.EmailDraftRepository;
import com.founderreach.repository.OutreachRecordRepository;
import com.founderreach.repository.StartupRepository;
import com.founderreach.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OutreachAnalyticsService {

    private final StartupRepository startupRepository;
    private final UserProfileRepository profileRepository;
    private final EmailDraftRepository emailDraftRepository;
    private final OutreachRecordRepository outreachRecordRepository;
    private final MatchingEngineService matchingEngineService;

    @Transactional(readOnly = true)
    public OutreachDtos.OutreachAnalyticsResponse computeAnalytics(Long userId) {
        List<Startup> allStartups = startupRepository.findAll();
        long totalCompanies = allStartups.size();

        UserProfile profile = profileRepository.findByUserId(userId).orElse(null);
        long relevantMatches = 0;
        if (profile != null) {
            for (Startup startup : allStartups) {
                StartupDtos.MatchBreakdownDto match = matchingEngineService.scoreMatch(profile, startup);
                if (match != null && match.overallScore() >= 60) {
                    relevantMatches++;
                }
            }
        }

        long emailsGenerated = emailDraftRepository.countByUserId(userId);
        List<OutreachRecord> records = outreachRecordRepository.findByUserIdOrderByUpdatedAtDesc(userId);

        Map<String, Long> breakdown = new LinkedHashMap<>();
        for (OutreachStatus status : OutreachStatus.values()) {
            breakdown.put(status.name(), 0L);
        }
        long followUpsScheduled = 0;
        for (OutreachRecord rec : records) {
            breakdown.computeIfPresent(rec.getStatus().name(), (k, v) -> v + 1);
            if (rec.getNextFollowUpDate() != null || rec.getStatus() == OutreachStatus.FOLLOW_UP) {
                followUpsScheduled++;
            }
        }

        long draftsSaved = emailsGenerated;
        long testEmailsSent = breakdown.getOrDefault(OutreachStatus.TEST_SENT.name(), 0L);
        long responsesRecorded = breakdown.getOrDefault(OutreachStatus.REPLIED.name(), 0L);

        return new OutreachDtos.OutreachAnalyticsResponse(
                totalCompanies,
                relevantMatches,
                emailsGenerated,
                draftsSaved,
                testEmailsSent,
                followUpsScheduled,
                responsesRecorded,
                breakdown,
                "All test sends are strictly gated to TEST_EMAIL (or simulated when SMTP is disabled); statuses and replies are tracked manually."
        );
    }
}
