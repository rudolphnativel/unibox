package com.unibox.mail.transport;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.AddressException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLException;

/** Turns low-level mail errors into short messages that are safe to show to users. */
final class MailErrors {

    private MailErrors() {}

    static String describe(Exception exception) {
        if (exception instanceof AuthenticationFailedException) {
            return "Authentication failed: check the username and password.";
        }
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof UnknownHostException) {
                return "Unknown server.";
            }
            if (cause instanceof SocketTimeoutException) {
                return "The server did not answer in time.";
            }
            if (cause instanceof ConnectException) {
                return "Connection refused by the server.";
            }
            if (cause instanceof SSLException) {
                return "The secure connection could not be established.";
            }
        }
        if (exception instanceof AddressException) {
            return "A recipient address is invalid.";
        }
        if (exception instanceof SendFailedException) {
            return "The server refused one of the recipients.";
        }
        return "Could not connect to the server.";
    }
}
