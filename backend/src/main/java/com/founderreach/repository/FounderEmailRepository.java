package com.founderreach.repository;

import com.founderreach.entity.FounderEmail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FounderEmailRepository extends JpaRepository<FounderEmail, Long> {
    List<FounderEmail> findByFounderIdOrderByIdAsc(Long founderId);
    Optional<FounderEmail> findByFounderIdAndEmailIgnoreCase(Long founderId, String email);
    boolean existsByEmailIgnoreCase(String email);
}
