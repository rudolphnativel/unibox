package com.unibox.auth.notification;

/**
 * Emails sent to account owners. Published by services, delivered after the transaction commits.
 */
public sealed interface AccountEmail {

    String recipient();

    record VerifyEmail(String recipient, String token) implements AccountEmail {
        @Override
        public String toString() {
            return "VerifyEmail[token=***]";
        }
    }

    record AccountAlreadyExists(String recipient) implements AccountEmail {
        @Override
        public String toString() {
            return "AccountAlreadyExists[]";
        }
    }

    record ResetPassword(String recipient, String token) implements AccountEmail {
        @Override
        public String toString() {
            return "ResetPassword[token=***]";
        }
    }

    record PasswordChanged(String recipient) implements AccountEmail {
        @Override
        public String toString() {
            return "PasswordChanged[]";
        }
    }
}
