package com.unibox.mail.repository;

import com.unibox.mail.entity.MailAccount;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Every lookup is scoped by owner: an id alone never gives access to an account. */
public interface MailAccountRepository extends JpaRepository<MailAccount, UUID> {

    List<MailAccount> findByUserIdOrderByLabelAsc(UUID userId);

    Optional<MailAccount> findByIdAndUserId(UUID id, UUID userId);

    boolean existsByUserIdAndEmailAddress(UUID userId, String emailAddress);
}
