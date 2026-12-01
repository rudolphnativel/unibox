package com.unibox.mail.exception;

import org.springframework.http.HttpStatus;

public class MessageNotFoundException extends ApiException {

    public MessageNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Message not found.");
    }
}
