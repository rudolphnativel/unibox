package com.unibox.mail.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SentMessageResponse(
        UUID id,
        UUID accountId,
        List<String> to,
        List<String> cc,
        String subject,
        Instant sentAt) {}
