package com.unibox.mail.repository;

import com.unibox.mail.entity.InboxMessage;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InboxMessageRepository extends JpaRepository<InboxMessage, UUID> {

    Page<InboxMessage> findByUserIdOrderByReceivedAtDesc(UUID userId, Pageable pageable);

    Page<InboxMessage> findByUserIdAndAccountIdOrderByReceivedAtDesc(
            UUID userId, UUID accountId, Pageable pageable);

    Optional<InboxMessage> findByIdAndUserId(UUID id, UUID userId);

    boolean existsByAccountIdAndUidValidityAndUid(UUID accountId, long uidValidity, long uid);
}
