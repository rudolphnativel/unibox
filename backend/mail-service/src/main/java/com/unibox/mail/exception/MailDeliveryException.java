package com.unibox.mail.exception;

import org.springframework.http.HttpStatus;

public class MailDeliveryException extends ApiException {

    public MailDeliveryException(String reason) {
        super(HttpStatus.BAD_GATEWAY, "The message could not be sent. " + reason);
    }
}
