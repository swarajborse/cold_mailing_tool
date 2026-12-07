package com.founderreach.repository;

import com.founderreach.entity.EmailDraft;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmailDraftRepository extends JpaRepository<EmailDraft, Long> {
    List<EmailDraft> findByUserIdOrderByUpdatedAtDesc(Long userId);
    Optional<EmailDraft> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
