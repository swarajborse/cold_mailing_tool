package com.founderreach.service;

import com.founderreach.dto.PageResponse;
import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.Startup;
import com.founderreach.entity.UserProfile;
import com.founderreach.exception.ResourceNotFoundException;
import com.founderreach.mapper.StartupMapper;
import com.founderreach.matching.MatchingEngineService;
import com.founderreach.repository.StartupRepository;
import com.founderreach.repository.UserProfileRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class StartupQueryService {

    private final StartupRepository startupRepository;
    private final UserProfileRepository profileRepository;
    private final MatchingEngineService matchingEngineService;
    private final StartupMapper startupMapper;

    @Transactional(readOnly = true)
    public PageResponse<StartupDtos.StartupSummaryDto> listStartups(
            Long userIdOrNull,
            String query,
            String industry,
            String location,
            String stage,
            String companySize,
            Boolean hasCareersPage,
            String sortBy,
            int page,
            int size
    ) {
        UserProfile profile = userIdOrNull != null
                ? profileRepository.findByUserId(userIdOrNull).orElse(null)
                : null;

        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));

        Specification<Startup> spec = buildSpec(query, industry, location, stage, companySize, hasCareersPage);

        // When sorting by relevance with a user profile, score all filtered records then paginate deterministically
        if ("relevance".equalsIgnoreCase(sortBy) && profile != null) {
            List<Startup> filtered = startupRepository.findAll(spec);
            List<StartupDtos.StartupSummaryDto> scored = filtered.stream()
                    .map(s -> startupMapper.toSummaryDto(s, matchingEngineService.scoreMatch(profile, s)))
                    .sorted(Comparator.comparingInt(
                            (StartupDtos.StartupSummaryDto dto) -> dto.match() != null ? dto.match().overallScore() : 0
                    ).reversed().thenComparing(StartupDtos.StartupSummaryDto::name))
                    .toList();

            int total = scored.size();
            int fromIndex = Math.min(safePage * safeSize, total);
            int toIndex = Math.min(fromIndex + safeSize, total);
            int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);

            return new PageResponse<>(
                    scored.subList(fromIndex, toIndex),
                    safePage,
                    safeSize,
                    total,
                    totalPages
            );
        }

        Sort sort = "name".equalsIgnoreCase(sortBy)
                ? Sort.by("name").ascending()
                : Sort.by("id").ascending();
        Page<Startup> pageResult = startupRepository.findAll(spec, PageRequest.of(safePage, safeSize, sort));
        List<StartupDtos.StartupSummaryDto> items = pageResult.getContent().stream()
                .map(s -> startupMapper.toSummaryDto(s, matchingEngineService.scoreMatch(profile, s)))
                .toList();

        return new PageResponse<>(
                items,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public List<StartupDtos.StartupSummaryDto> getRecommendedStartups(Long userId, int limit) {
        UserProfile profile = profileRepository.findByUserId(userId).orElse(null);
        List<Startup> all = startupRepository.findAll();
        return all.stream()
                .map(s -> startupMapper.toSummaryDto(s, matchingEngineService.scoreMatch(profile, s)))
                .sorted(Comparator.comparingInt(
                        (StartupDtos.StartupSummaryDto dto) -> dto.match() != null ? dto.match().overallScore() : 0
                ).reversed().thenComparing(StartupDtos.StartupSummaryDto::name))
                .limit(Math.max(1, Math.min(50, limit)))
                .toList();
    }

    @Transactional(readOnly = true)
    public StartupDtos.StartupDetailDto getStartupById(Long startupId, Long userIdOrNull) {
        Startup startup = startupRepository.findById(startupId)
                .orElseThrow(() -> new ResourceNotFoundException("Startup not found with id: " + startupId));
        UserProfile profile = userIdOrNull != null
                ? profileRepository.findByUserId(userIdOrNull).orElse(null)
                : null;
        return startupMapper.toDetailDto(startup, matchingEngineService.scoreMatch(profile, startup));
    }

    @Transactional(readOnly = true)
    public StartupDtos.StartupFilterMetadataDto getFilterMetadata() {
        return new StartupDtos.StartupFilterMetadataDto(
                startupRepository.findDistinctIndustries(),
                startupRepository.findDistinctLocations(),
                startupRepository.findDistinctStages(),
                startupRepository.findDistinctCompanySizes()
        );
    }

    private Specification<Startup> buildSpec(
            String query,
            String industry,
            String location,
            String stage,
            String companySize,
            Boolean hasCareersPage
    ) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("industry")), pattern),
                        cb.like(cb.lower(root.get("location")), pattern)
                ));
            }
            if (industry != null && !industry.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("industry")), "%" + industry.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (location != null && !location.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("location")), "%" + location.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (stage != null && !stage.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("stage")), "%" + stage.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (companySize != null && !companySize.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("companySize")), "%" + companySize.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (Boolean.TRUE.equals(hasCareersPage)) {
                predicates.add(cb.and(
                        cb.isNotNull(root.get("careersPage")),
                        cb.notEqual(cb.trim(root.get("careersPage")), "")
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
