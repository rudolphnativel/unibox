package com.unibox.mail.dto.response;

import com.unibox.mail.model.MailProvider;
import com.unibox.mail.model.TransportSecurity;

public record MailProviderResponse(
        MailProvider id,
        String name,
        String smtpHost,
        Integer smtpPort,
        TransportSecurity smtpSecurity,
        String imapHost,
        Integer imapPort,
        TransportSecurity imapSecurity,
        String help) {}
