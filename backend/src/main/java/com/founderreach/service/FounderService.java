package com.founderreach.service;

import com.founderreach.dto.FounderDtos;
import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.Founder;
import com.founderreach.exception.ResourceNotFoundException;
import com.founderreach.mapper.FounderMapper;
import com.founderreach.repository.FounderRepository;
import com.founderreach.repository.StartupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FounderService {

    private final FounderRepository founderRepository;
    private final StartupRepository startupRepository;
    private final FounderMapper founderMapper;

    @Transactional(readOnly = true)
    public FounderDtos.FounderDto getFounderById(Long founderId) {
        Founder founder = founderRepository.findById(founderId)
                .orElseThrow(() -> new ResourceNotFoundException("Founder not found with id: " + founderId));
        List<StartupDtos.StartupSourceDto> sources = founder.getStartup().getSources().stream()
                .map(founderMapper::toSourceDto)
                .toList();
        return founderMapper.toDetailDto(founder, sources);
    }

    @Transactional(readOnly = true)
    public List<FounderDtos.FounderDto> getFoundersByStartup(Long startupId) {
        if (!startupRepository.existsById(startupId)) {
            throw new ResourceNotFoundException("Startup not found with id: " + startupId);
        }
        return founderRepository.findByStartupIdOrderByIdAsc(startupId).stream()
                .map(f -> {
                    List<StartupDtos.StartupSourceDto> sources = f.getStartup().getSources().stream()
                            .map(founderMapper::toSourceDto)
                            .toList();
                    return founderMapper.toDetailDto(f, sources);
                })
                .toList();
    }
}
