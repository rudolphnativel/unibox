package com.unibox.mail.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

public record InboxMessageDetail(
        UUID id,
        UUID accountId,
        String fromAddress,
        String fromName,
        String toAddresses,
        String subject,
        Instant receivedAt,
        boolean seen,
        String textBody,
        @Schema(description = "Sanitised HTML; display it in a sandboxed frame") String htmlBody) {}
