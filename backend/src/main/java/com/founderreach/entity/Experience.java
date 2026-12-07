package com.founderreach.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "user_experiences")
@Getter
@Setter
@NoArgsConstructor
public class Experience {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private UserProfile profile;

    @Column(nullable = false, length = 255)
    private String organization;

    @Column(name = "role_title", nullable = false, length = 255)
    private String roleTitle;

    @Column(length = 120)
    private String duration;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_internship", nullable = false)
    private Boolean isInternship = false;
}
