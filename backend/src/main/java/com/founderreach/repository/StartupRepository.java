package com.founderreach.repository;

import com.founderreach.entity.Startup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StartupRepository extends JpaRepository<Startup, Long>, JpaSpecificationExecutor<Startup> {
    Optional<Startup> findByNameIgnoreCase(String name);
    Optional<Startup> findBySlug(String slug);

    @Query("SELECT DISTINCT s.industry FROM Startup s ORDER BY s.industry ASC")
    List<String> findDistinctIndustries();

    @Query("SELECT DISTINCT s.location FROM Startup s ORDER BY s.location ASC")
    List<String> findDistinctLocations();

    @Query("SELECT DISTINCT s.stage FROM Startup s WHERE s.stage IS NOT NULL ORDER BY s.stage ASC")
    List<String> findDistinctStages();

    @Query("SELECT DISTINCT s.companySize FROM Startup s WHERE s.companySize IS NOT NULL ORDER BY s.companySize ASC")
    List<String> findDistinctCompanySizes();
}
