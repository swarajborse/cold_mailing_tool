package com.founderreach.repository;

import com.founderreach.entity.Founder;
import com.founderreach.entity.Startup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class StartupRepositoryTest {

    @Autowired
    private StartupRepository startupRepository;

    @Autowired
    private FounderRepository founderRepository;

    @Test
    void seededIndianStartupsAndFoundersAreLoadedWithProvenance() {
        List<Startup> startups = startupRepository.findAll();

        assertThat(startups.size()).isGreaterThanOrEqualTo(30);

        Startup sarvam = startupRepository.findByNameIgnoreCase("Sarvam AI").orElseThrow();
        assertThat(sarvam.getLocation()).isEqualTo("Bengaluru");
        assertThat(sarvam.getWebsite()).isEqualTo("https://www.sarvam.ai");

        List<Founder> founders = founderRepository.findByStartupIdOrderByIdAsc(sarvam.getId());
        assertThat(founders).extracting(Founder::getName)
                .contains("Dr. Vivek Raghavan", "Dr. Pratyush Kumar");
    }
}
