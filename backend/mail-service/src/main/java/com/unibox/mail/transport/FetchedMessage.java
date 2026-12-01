package com.unibox.mail.transport;

import java.time.Instant;

/** A message read from IMAP; the HTML body is raw and must be sanitised before storage. */
public record FetchedMessage(
        long uid,
        String fromAddress,
        String fromName,
        String toAddresses,
        String subject,
        String textBody,
        String rawHtmlBody,
        Instant receivedAt) {}
