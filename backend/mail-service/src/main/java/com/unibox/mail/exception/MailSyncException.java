package com.unibox.mail.exception;

import org.springframework.http.HttpStatus;

public class MailSyncException extends ApiException {

    public MailSyncException(String reason) {
        super(HttpStatus.BAD_GATEWAY, "The inbox could not be read. " + reason);
    }
}
