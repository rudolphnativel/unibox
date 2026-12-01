package com.unibox.mail.transport;

import jakarta.mail.Address;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.InternetAddress;

import java.io.IOException;
import java.time.Instant;
import java.util.Date;

/** Extracts the fields Unibox keeps from a MIME message, with size limits. */
final class MessageReader {

    private static final int MAX_BODY_CHARS = 500_000;
    private static final int MAX_DEPTH = 10;

    private MessageReader() {}

    static FetchedMessage read(Message message, long uid) throws MessagingException, IOException {
        Bodies bodies = new Bodies();
        collect(message, bodies, 0);
        Address[] from = message.getFrom();
        InternetAddress sender =
                from != null && from.length > 0 && from[0] instanceof InternetAddress address
                        ? address
                        : null;
        Address[] to = message.getRecipients(Message.RecipientType.TO);
        return new FetchedMessage(
                uid,
                sender == null ? null : truncate(sender.getAddress(), 254),
                sender == null ? null : truncate(sender.getPersonal(), 200),
                to == null ? null : truncate(InternetAddress.toString(to), 10_000),
                truncate(message.getSubject(), 998),
                bodies.text,
                bodies.html,
                receivedAt(message));
    }

    private static void collect(Part part, Bodies bodies, int depth)
            throws MessagingException, IOException {
        if (depth > MAX_DEPTH || Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
            return;
        }
        if (part.isMimeType("text/plain") && bodies.text == null) {
            bodies.text = truncate(part.getContent().toString(), MAX_BODY_CHARS);
        } else if (part.isMimeType("text/html") && bodies.html == null) {
            bodies.html = truncate(part.getContent().toString(), MAX_BODY_CHARS);
        } else if (part.isMimeType("multipart/*")
                && part.getContent() instanceof Multipart multipart) {
            for (int index = 0; index < multipart.getCount(); index++) {
                collect(multipart.getBodyPart(index), bodies, depth + 1);
            }
        }
    }

    private static Instant receivedAt(Message message) throws MessagingException {
        Date date = message.getReceivedDate();
        if (date == null) {
            date = message.getSentDate();
        }
        return date == null ? Instant.now() : date.toInstant();
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private static final class Bodies {
        private String text;
        private String html;
    }
}
