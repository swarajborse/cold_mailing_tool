package com.founderreach.repository;

import com.founderreach.entity.OutreachRecord;
import com.founderreach.entity.OutreachStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OutreachRecordRepository extends JpaRepository<OutreachRecord, Long> {
    List<OutreachRecord> findByUserIdOrderByUpdatedAtDesc(Long userId);
    Optional<OutreachRecord> findByIdAndUserId(Long id, Long userId);
    Optional<OutreachRecord> findByUserIdAndFounderId(Long userId, Long founderId);
    boolean existsByUserIdAndFounderId(Long userId, Long founderId);
    long countByUserIdAndStatus(Long userId, OutreachStatus status);
}
