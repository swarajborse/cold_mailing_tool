package com.founderreach.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "startup_sources")
@Getter
@Setter
@NoArgsConstructor
public class StartupSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "startup_id", nullable = false)
    private Startup startup;

    @Column(name = "source_name", nullable = false, length = 160)
    private String sourceName;

    @Column(name = "source_url", nullable = false, length = 600)
    private String sourceUrl;

    @Column(name = "source_type", nullable = false, length = 80)
    private String sourceType;

    @Column(name = "verified_at")
    private LocalDate verifiedAt;
}
