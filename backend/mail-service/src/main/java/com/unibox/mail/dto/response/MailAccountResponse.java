package com.unibox.mail.dto.response;

import com.unibox.mail.model.MailProvider;
import com.unibox.mail.model.TransportSecurity;

import java.time.Instant;
import java.util.UUID;

/** Deliberately has no password field: credentials never leave the service. */
public record MailAccountResponse(
        UUID id,
        String label,
        String emailAddress,
        String displayName,
        MailProvider provider,
        String smtpHost,
        int smtpPort,
        TransportSecurity smtpSecurity,
        String imapHost,
        int imapPort,
        TransportSecurity imapSecurity,
        String username,
        Instant lastSyncAt,
        Instant createdAt) {}
