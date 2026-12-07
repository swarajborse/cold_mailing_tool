package com.founderreach.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "founder_emails")
@Getter
@Setter
@NoArgsConstructor
public class FounderEmail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "founder_id", nullable = false)
    private Founder founder;

    @Column(nullable = false, length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "contact_type", nullable = false, length = 60)
    private EmailContactType contactType = EmailContactType.FOUNDER_DIRECT;

    @Column(name = "source_url", length = 600)
    private String sourceUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "discovery_method", nullable = false, length = 120)
    private DiscoveryMethod discoveryMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 40)
    private VerificationStatus verificationStatus = VerificationStatus.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(name = "confidence_level", nullable = false, length = 30)
    private ConfidenceLevel confidenceLevel = ConfidenceLevel.UNVERIFIED;

    @Column(name = "mx_records", columnDefinition = "TEXT")
    private String mxRecords;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "last_checked_at")
    private Instant lastCheckedAt;
}
