package com.founderreach.outreach;

import com.founderreach.dto.OutreachDtos;
import com.founderreach.entity.*;
import com.founderreach.exception.BadRequestException;
import com.founderreach.exception.DuplicateResourceException;
import com.founderreach.exception.ResourceNotFoundException;
import com.founderreach.mapper.OutreachMapper;
import com.founderreach.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OutreachService {

    private final OutreachRecordRepository outreachRepository;
    private final UserRepository userRepository;
    private final StartupRepository startupRepository;
    private final FounderRepository founderRepository;
    private final EmailDraftRepository emailDraftRepository;
    private final OutreachMapper outreachMapper;

    @Transactional(readOnly = true)
    public List<OutreachDtos.OutreachRecordResponse> listUserOutreach(Long userId) {
        return outreachRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(outreachMapper::toResponse)
                .toList();
    }

    @Transactional
    public OutreachDtos.OutreachRecordResponse createOutreach(Long userId, OutreachDtos.CreateOutreachRequest request) {
        if (outreachRepository.existsByUserIdAndFounderId(userId, request.founderId())) {
            throw new DuplicateResourceException(
                    "An outreach record already exists for this founder. Update the existing record instead to avoid duplicate outreach."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Startup startup = startupRepository.findById(request.startupId())
                .orElseThrow(() -> new ResourceNotFoundException("Startup not found"));
        Founder founder = founderRepository.findById(request.founderId())
                .orElseThrow(() -> new ResourceNotFoundException("Founder not found"));

        if (!founder.getStartup().getId().equals(startup.getId())) {
            throw new BadRequestException("Founder does not belong to the selected startup.");
        }

        EmailDraft draft = null;
        if (request.emailDraftId() != null) {
            draft = emailDraftRepository.findByIdAndUserId(request.emailDraftId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Email draft not found"));
        }

        OutreachStatus status = request.status() != null ? request.status() : OutreachStatus.DRAFT;

        OutreachRecord record = new OutreachRecord();
        record.setUser(user);
        record.setStartup(startup);
        record.setFounder(founder);
        record.setEmailDraft(draft);
        record.setEmailSubject(request.emailSubject().trim());
        record.setStatus(status);
        record.setNotes(request.notes());
        record.setNextFollowUpDate(request.nextFollowUpDate());
        record.setIsSimulated(true);
        if (status == OutreachStatus.TEST_SENT) {
            record.setSentAt(Instant.now());
        }

        return outreachMapper.toResponse(outreachRepository.save(record));
    }

    @Transactional
    public OutreachDtos.OutreachRecordResponse updateOutreach(Long userId, Long id, OutreachDtos.UpdateOutreachRequest request) {
        OutreachRecord record = outreachRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Outreach record not found with id: " + id));

        record.setStatus(request.status());
        record.setNotes(request.notes());
        record.setNextFollowUpDate(request.nextFollowUpDate());
        if (request.status() == OutreachStatus.TEST_SENT && record.getSentAt() == null) {
            record.setSentAt(Instant.now());
        }

        return outreachMapper.toResponse(outreachRepository.save(record));
    }
}
