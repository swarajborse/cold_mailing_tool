package com.founderreach.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "startups")
@Getter
@Setter
@NoArgsConstructor
public class Startup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String name;

    @Column(nullable = false, unique = true, length = 255)
    private String slug;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 500)
    private String website;

    @Column(length = 255)
    private String domain;

    @Column(nullable = false, length = 160)
    private String industry;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(length = 120)
    private String stage;

    @Column(name = "company_size", length = 120)
    private String companySize;

    @Column(name = "careers_page", length = 500)
    private String careersPage;

    @Column(name = "linkedin_url", length = 500)
    private String linkedinUrl;

    @Column(name = "funding_info", columnDefinition = "TEXT")
    private String fundingInfo;

    @Column(name = "public_contact_email", length = 255)
    private String publicContactEmail;

    @Column(name = "last_verified_date")
    private LocalDate lastVerifiedDate;

    @OneToMany(mappedBy = "startup", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<Founder> founders = new ArrayList<>();

    @OneToMany(mappedBy = "startup", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<StartupSource> sources = new ArrayList<>();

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
