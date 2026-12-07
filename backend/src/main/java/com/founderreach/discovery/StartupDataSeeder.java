package com.founderreach.discovery;

import com.founderreach.config.AppProperties;
import com.founderreach.dto.StartupDtos;
import com.founderreach.repository.StartupRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
@Order(1)
@RequiredArgsConstructor
public class StartupDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupDataSeeder.class);

    private final AppProperties properties;
    private final StartupRepository startupRepository;
    private final CsvStartupImportService csvStartupImportService;
    private final ResourceLoader resourceLoader;

    @Override
    public void run(String... args) {
        if (!properties.getSeed().isEnabled()) {
            log.info("Startup CSV seeding is disabled.");
            return;
        }
        if (startupRepository.count() > 0) {
            log.info("Startup database already contains {} records; skipping initial seed.", startupRepository.count());
            return;
        }

        String location = properties.getSeed().getCsvPath();
        Resource resource = resourceLoader.getResource(location);
        if (!resource.exists()) {
            log.warn("Startup seed CSV not found at {}", location);
            return;
        }

        try (InputStream is = resource.getInputStream()) {
            StartupDtos.CsvImportResultDto result = csvStartupImportService.importFromStream(is);
            log.info("Seeded {} Indian startups ({} founders) from {}",
                    result.startupsCreated(), result.foundersCreated(), location);
        } catch (Exception ex) {
            log.error("Failed to seed startup database from {}", location, ex);
        }
    }
}
