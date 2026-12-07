package com.founderreach.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "founders")
@Getter
@Setter
@NoArgsConstructor
public class Founder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "startup_id", nullable = false)
    private Startup startup;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(length = 255)
    private String role;

    @Column(columnDefinition = "TEXT")
    private String background;

    @Column(name = "public_profile_url", length = 500)
    private String publicProfileUrl;

    @Column(name = "source_url", length = 600)
    private String sourceUrl;

    @Column(name = "last_verified_date")
    private LocalDate lastVerifiedDate;

    @OneToMany(mappedBy = "founder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<FounderEmail> emails = new ArrayList<>();
}
