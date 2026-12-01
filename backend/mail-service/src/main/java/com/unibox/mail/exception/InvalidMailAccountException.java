package com.unibox.mail.exception;

import org.springframework.http.HttpStatus;

public class InvalidMailAccountException extends ApiException {

    public InvalidMailAccountException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
