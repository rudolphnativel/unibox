package com.unibox.auth.exception;

import org.springframework.http.HttpStatus;

public class InvalidTokenException extends ApiException {

    public InvalidTokenException() {
        super(HttpStatus.BAD_REQUEST, "This link is invalid or has expired.");
    }
}
