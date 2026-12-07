package com.founderreach.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "email_drafts")
@Getter
@Setter
@NoArgsConstructor
public class EmailDraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "startup_id", nullable = false)
    private Startup startup;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "founder_id", nullable = false)
    private Founder founder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "founder_email_id")
    private FounderEmail founderEmail;

    @Column(nullable = false, length = 300)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "word_count", nullable = false)
    private Integer wordCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "generation_mode", nullable = false, length = 40)
    private GenerationMode generationMode = GenerationMode.RULE_BASED;

    @Column(name = "model_name", length = 120)
    private String modelName;

    @Column(name = "grounding_verified", nullable = false)
    private Boolean groundingVerified = true;

    @Column(name = "grounding_notes", columnDefinition = "TEXT")
    private String groundingNotes;

    @Column(name = "personalization_signals", columnDefinition = "TEXT")
    private String personalizationSignals;

    @Column(name = "generation_inputs_snapshot", columnDefinition = "TEXT")
    private String generationInputsSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private EmailDraftStatus status = EmailDraftStatus.DRAFT;

    @Column(name = "last_test_recipient", length = 255)
    private String lastTestRecipient;

    @Column(name = "last_test_delivery_mode", length = 40)
    private String lastTestDeliveryMode;

    @Column(name = "last_test_sent_at")
    private Instant lastTestSentAt;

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
