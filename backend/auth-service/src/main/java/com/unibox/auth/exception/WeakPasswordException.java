package com.unibox.auth.exception;

import org.springframework.http.HttpStatus;

public class WeakPasswordException extends ApiException {

    public WeakPasswordException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
