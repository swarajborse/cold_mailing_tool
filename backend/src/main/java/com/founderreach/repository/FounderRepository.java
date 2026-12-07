package com.founderreach.repository;

import com.founderreach.entity.Founder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FounderRepository extends JpaRepository<Founder, Long> {
    List<Founder> findByStartupIdOrderByIdAsc(Long startupId);
    Optional<Founder> findByStartupIdAndNameIgnoreCase(Long startupId, String name);
}
