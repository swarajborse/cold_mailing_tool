package com.founderreach.service;

import com.founderreach.dto.ProfileDtos;
import com.founderreach.entity.User;
import com.founderreach.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(2)
@RequiredArgsConstructor
public class DemoUserInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfileService profileService;

    @Override
    public void run(String... args) {
        final String demoEmail = "demo@founderreach.in";
        if (userRepository.existsByEmailIgnoreCase(demoEmail)) {
            return;
        }

        User demo = new User();
        demo.setFullName("Arjun Mehta");
        demo.setEmail(demoEmail);
        demo.setPasswordHash(passwordEncoder.encode("DemoPass@123"));
        demo.setRole("USER");
        User saved = userRepository.save(demo);

        ProfileDtos.UpdateProfileRequest profileReq = new ProfileDtos.UpdateProfileRequest(
                "Arjun Mehta",
                demoEmail,
                "Final-year B.Tech CS Student • Java, Spring Boot & Distributed Backend",
                "Bengaluru",
                "Looking for backend software engineering or developer-tools roles at early and growth-stage Indian startups building API infrastructure, observability, or fintech platforms.",
                true,
                List.of(
                        new ProfileDtos.SkillDto(null, "Java", "Backend", "Advanced", "MANUAL"),
                        new ProfileDtos.SkillDto(null, "Spring Boot", "Backend", "Advanced", "MANUAL"),
                        new ProfileDtos.SkillDto(null, "PostgreSQL", "Database", "Intermediate", "MANUAL"),
                        new ProfileDtos.SkillDto(null, "React", "Frontend", "Intermediate", "MANUAL"),
                        new ProfileDtos.SkillDto(null, "Docker", "DevOps", "Intermediate", "MANUAL"),
                        new ProfileDtos.SkillDto(null, "REST API", "Backend", "Advanced", "MANUAL")
                ),
                List.of(
                        new ProfileDtos.EducationDto(
                                null,
                                "RV College of Engineering, Bengaluru",
                                "B.Tech",
                                "Computer Science & Engineering",
                                "2027",
                                "8.9 CGPA"
                        )
                ),
                List.of(
                        new ProfileDtos.ExperienceDto(
                                null,
                                "CloudScale Systems",
                                "Backend Engineering Intern",
                                "May 2026 - Jul 2026",
                                "Built Spring Boot microservices and PostgreSQL query indexing pipelines reducing API p95 latency.",
                                true
                        )
                ),
                List.of(
                        new ProfileDtos.ProjectDto(
                                null,
                                "TracePulse API Monitor",
                                "Lightweight OpenTelemetry ingestion collector and alerting dashboard for Spring Boot services.",
                                "Java, Spring Boot, PostgreSQL, React, Docker",
                                "https://github.com/example/tracepulse"
                        )
                ),
                List.of("Developer Tools & Observability", "Fintech", "AI & Machine Learning"),
                List.of("Bengaluru", "Remote"),
                List.of("SigNoz", "SuprSend", "Setu")
        );
        profileService.updateProfile(saved.getId(), profileReq);
        log.info("Initialized demo user account ({}) for immediate walkthroughs.", demoEmail);
    }
}
