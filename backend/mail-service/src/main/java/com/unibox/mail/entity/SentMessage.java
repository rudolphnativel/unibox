package com.unibox.mail.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Record of a message sent through Unibox. The body is not kept. */
@Entity
@Table(name = "sent_messages")
public class SentMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Column(name = "to_addresses", nullable = false)
    private String toAddresses;

    @Column(name = "cc_addresses")
    private String ccAddresses;

    @Column(nullable = false, length = 255)
    private String subject;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    protected SentMessage() {}

    public SentMessage(
            UUID userId,
            UUID accountId,
            String toAddresses,
            String ccAddresses,
            String subject,
            Instant sentAt) {
        this.userId = userId;
        this.accountId = accountId;
        this.toAddresses = toAddresses;
        this.ccAddresses = ccAddresses;
        this.subject = subject;
        this.sentAt = sentAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getToAddresses() {
        return toAddresses;
    }

    public String getCcAddresses() {
        return ccAddresses;
    }

    public String getSubject() {
        return subject;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof SentMessage message && id != null && id.equals(message.id);
    }

    @Override
    public int hashCode() {
        return SentMessage.class.hashCode();
    }
}
