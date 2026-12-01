package com.unibox.mail.exception;

import org.springframework.http.HttpStatus;

/** Also used for accounts of other users, so that their existence is not revealed. */
public class MailAccountNotFoundException extends ApiException {

    public MailAccountNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Mail account not found.");
    }
}
