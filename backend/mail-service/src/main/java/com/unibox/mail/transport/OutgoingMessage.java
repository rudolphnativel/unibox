package com.unibox.mail.transport;

import java.util.List;

public record OutgoingMessage(
        String from,
        String fromName,
        List<String> to,
        List<String> cc,
        String subject,
        String body) {}
