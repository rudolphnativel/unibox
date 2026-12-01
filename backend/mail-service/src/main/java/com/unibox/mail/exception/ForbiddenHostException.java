package com.unibox.mail.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenHostException extends ApiException {

    public ForbiddenHostException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
