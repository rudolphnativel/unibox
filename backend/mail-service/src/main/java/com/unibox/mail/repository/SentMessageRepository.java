package com.unibox.mail.repository;

import com.unibox.mail.entity.SentMessage;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.UUID;

public interface SentMessageRepository extends JpaRepository<SentMessage, UUID> {

    Page<SentMessage> findByUserIdOrderBySentAtDesc(UUID userId, Pageable pageable);

    long countByUserIdAndSentAtAfter(UUID userId, Instant since);
}
