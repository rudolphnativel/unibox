package com.unibox.mail.dto.response;

import java.time.Instant;
import java.util.UUID;

public record InboxMessageSummary(
        UUID id,
        UUID accountId,
        String fromAddress,
        String fromName,
        String subject,
        String preview,
        Instant receivedAt,
        boolean seen) {}
