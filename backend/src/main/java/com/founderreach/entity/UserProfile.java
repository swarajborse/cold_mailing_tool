package com.founderreach.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "user_profiles")
@Getter
@Setter
@NoArgsConstructor
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(length = 255)
    private String headline;

    @Column(length = 255)
    private String location;

    @Column(name = "career_goals", columnDefinition = "TEXT")
    private String careerGoals;

    @Column(name = "resume_file_name", length = 255)
    private String resumeFileName;

    @Column(name = "resume_raw_text", columnDefinition = "TEXT")
    private String resumeRawText;

    @Enumerated(EnumType.STRING)
    @Column(name = "resume_parse_status", nullable = false, length = 40)
    private ResumeParseStatus resumeParseStatus = ResumeParseStatus.NONE;

    @Column(name = "resume_parsed_at")
    private Instant resumeParsedAt;

    @Column(name = "completeness_score", nullable = false)
    private Integer completenessScore = 0;

    @Column(name = "onboarding_completed", nullable = false)
    private Boolean onboardingCompleted = false;

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Skill> skills = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Education> educations = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Experience> experiences = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Project> projects = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "user_preferred_industries", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "industry", nullable = false, length = 255)
    private Set<String> preferredIndustries = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "user_preferred_locations", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "location", nullable = false, length = 255)
    private Set<String> preferredLocations = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "user_target_companies", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "company_name", nullable = false, length = 255)
    private Set<String> targetCompanies = new LinkedHashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
