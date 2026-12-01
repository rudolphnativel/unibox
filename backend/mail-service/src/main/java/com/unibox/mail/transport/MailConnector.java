package com.unibox.mail.transport;

import com.unibox.mail.config.MailServiceProperties;
import com.unibox.mail.model.TransportSecurity;
import com.unibox.mail.security.HostGuard;

import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.Transport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Properties;

/** Opens SMTP and IMAP connections with timeouts, server identity checks and the host guard. */
@Component
public class MailConnector {

    private static final Logger log = LoggerFactory.getLogger(MailConnector.class);

    private final HostGuard hostGuard;
    private final String timeoutMillis;

    public MailConnector(HostGuard hostGuard, MailServiceProperties properties) {
        this.hostGuard = hostGuard;
        this.timeoutMillis = Long.toString(properties.connectionTimeout().toMillis());
    }

    public ConnectionCheck checkSmtp(MailServerSettings smtp) {
        try (Transport transport = openSmtp(smtp)) {
            return ConnectionCheck.success();
        } catch (MessagingException exception) {
            log.info("SMTP check failed for {}: {}", smtp.host(), exception.getMessage());
            return ConnectionCheck.failure(MailErrors.describe(exception));
        }
    }

    public ConnectionCheck checkImap(MailServerSettings imap) {
        try (Store store = openImap(imap)) {
            return ConnectionCheck.success();
        } catch (MessagingException exception) {
            log.info("IMAP check failed for {}: {}", imap.host(), exception.getMessage());
            return ConnectionCheck.failure(MailErrors.describe(exception));
        }
    }

    Transport openSmtp(MailServerSettings smtp) throws MessagingException {
        hostGuard.check(smtp.host(), smtp.port(), smtp.security());
        Session session = Session.getInstance(smtpProperties(smtp));
        Transport transport = session.getTransport("smtp");
        transport.connect(smtp.host(), smtp.port(), smtp.username(), smtp.password());
        return transport;
    }

    Store openImap(MailServerSettings imap) throws MessagingException {
        hostGuard.check(imap.host(), imap.port(), imap.security());
        String protocol = imap.security() == TransportSecurity.SSL ? "imaps" : "imap";
        Session session = Session.getInstance(imapProperties(imap, protocol));
        Store store = session.getStore(protocol);
        store.connect(imap.host(), imap.port(), imap.username(), imap.password());
        return store;
    }

    private Properties smtpProperties(MailServerSettings smtp) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.connectiontimeout", timeoutMillis);
        props.put("mail.smtp.timeout", timeoutMillis);
        props.put("mail.smtp.writetimeout", timeoutMillis);
        switch (smtp.security()) {
            case SSL -> {
                props.put("mail.smtp.ssl.enable", "true");
                props.put("mail.smtp.ssl.checkserveridentity", "true");
            }
            case STARTTLS -> {
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.starttls.required", "true");
                props.put("mail.smtp.ssl.checkserveridentity", "true");
            }
            case NONE -> {
                // Only reachable when insecure transport is allowed (local development).
            }
        }
        return props;
    }

    private Properties imapProperties(MailServerSettings imap, String protocol) {
        Properties props = new Properties();
        String prefix = "mail." + protocol + ".";
        props.put(prefix + "connectiontimeout", timeoutMillis);
        props.put(prefix + "timeout", timeoutMillis);
        props.put(prefix + "writetimeout", timeoutMillis);
        props.put(prefix + "ssl.checkserveridentity", "true");
        if (imap.security() == TransportSecurity.STARTTLS) {
            props.put(prefix + "starttls.enable", "true");
            props.put(prefix + "starttls.required", "true");
        }
        return props;
    }
}
