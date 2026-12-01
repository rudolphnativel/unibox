package com.unibox.mail.service;

import com.unibox.mail.dto.response.MailProviderResponse;
import com.unibox.mail.model.MailProvider;
import com.unibox.mail.model.TransportSecurity;

import org.springframework.stereotype.Service;

import java.util.List;

/** Server settings of common providers, so that users only type their credentials. */
@Service
public class ProviderCatalog {

    private static final List<MailProviderResponse> PROVIDERS =
            List.of(
                    new MailProviderResponse(
                            MailProvider.GMAIL,
                            "Gmail",
                            "smtp.gmail.com",
                            465,
                            TransportSecurity.SSL,
                            "imap.gmail.com",
                            993,
                            TransportSecurity.SSL,
                            "Use an app password: Google account, Security, App passwords."),
                    new MailProviderResponse(
                            MailProvider.HOSTINGER,
                            "Hostinger",
                            "smtp.hostinger.com",
                            465,
                            TransportSecurity.SSL,
                            "imap.hostinger.com",
                            993,
                            TransportSecurity.SSL,
                            "Use the full email address as username."),
                    new MailProviderResponse(
                            MailProvider.OVH,
                            "OVHcloud",
                            "ssl0.ovh.net",
                            465,
                            TransportSecurity.SSL,
                            "ssl0.ovh.net",
                            993,
                            TransportSecurity.SSL,
                            "Use the full email address as username."),
                    new MailProviderResponse(
                            MailProvider.CUSTOM,
                            "Other provider",
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            "Enter the SMTP and IMAP settings given by your provider."));

    public List<MailProviderResponse> all() {
        return PROVIDERS;
    }
}
