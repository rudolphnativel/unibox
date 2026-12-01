package com.unibox.mail.transport;

import com.unibox.mail.config.MailServiceProperties;
import com.unibox.mail.exception.MailDeliveryException;
import com.unibox.mail.exception.MailSyncException;
import com.unibox.mail.model.TransportSecurity;
import com.unibox.mail.security.HostGuard;

import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.Transport;
import jakarta.mail.UIDFolder;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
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

    /** Sends a plain-text message; recipients are parsed strictly before anything is sent. */
    public void send(MailServerSettings smtp, OutgoingMessage outgoing) {
        try (Transport transport = openSmtp(smtp)) {
            MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
            message.setFrom(new InternetAddress(outgoing.from(), outgoing.fromName(), "UTF-8"));
            message.setRecipients(Message.RecipientType.TO, parse(outgoing.to()));
            if (!outgoing.cc().isEmpty()) {
                message.setRecipients(Message.RecipientType.CC, parse(outgoing.cc()));
            }
            message.setSubject(outgoing.subject(), "UTF-8");
            message.setText(outgoing.body(), "UTF-8");
            message.setSentDate(new Date());
            message.saveChanges();
            transport.sendMessage(message, message.getAllRecipients());
        } catch (MessagingException | UnsupportedEncodingException exception) {
            log.info("Sending through {} failed: {}", smtp.host(), exception.getMessage());
            throw new MailDeliveryException(MailErrors.describe(exception));
        }
    }

    private static InternetAddress[] parse(List<String> addresses) throws AddressException {
        InternetAddress[] parsed = new InternetAddress[addresses.size()];
        for (int index = 0; index < addresses.size(); index++) {
            parsed[index] = new InternetAddress(addresses.get(index), true);
        }
        return parsed;
    }

    /**
     * Reads the inbox in read-only mode, so that nothing changes on the server. Only messages after
     * {@code lastUid} are returned, at most {@code max} of the newest ones.
     */
    public FetchResult fetchInbox(
            MailServerSettings imap, Long knownUidValidity, long lastUid, int max) {
        try (Store store = openImap(imap);
                Folder folder = store.getFolder("INBOX")) {
            folder.open(Folder.READ_ONLY);
            UIDFolder uidFolder = (UIDFolder) folder;
            long uidValidity = uidFolder.getUIDValidity();
            boolean sameNumbering = knownUidValidity != null && knownUidValidity == uidValidity;
            long firstUid = sameNumbering ? lastUid + 1 : 1;
            long highest = sameNumbering ? lastUid : 0;

            List<Message> fresh = new ArrayList<>();
            for (Message message : uidFolder.getMessagesByUID(firstUid, UIDFolder.MAXUID)) {
                long uid = uidFolder.getUID(message);
                // A UID range always contains the last message, even when it is older.
                if (uid >= firstUid) {
                    fresh.add(message);
                    highest = Math.max(highest, uid);
                }
            }
            List<FetchedMessage> fetched = new ArrayList<>();
            for (Message message : fresh.subList(Math.max(0, fresh.size() - max), fresh.size())) {
                fetched.add(MessageReader.read(message, uidFolder.getUID(message)));
            }
            return new FetchResult(uidValidity, highest, fetched);
        } catch (MessagingException | IOException exception) {
            log.info("Reading the inbox on {} failed: {}", imap.host(), exception.getMessage());
            throw new MailSyncException(MailErrors.describe(exception));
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
