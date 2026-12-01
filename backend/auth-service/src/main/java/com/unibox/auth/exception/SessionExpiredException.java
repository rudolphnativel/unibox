package com.unibox.auth.exception;

import org.springframework.http.HttpStatus;

public class SessionExpiredException extends ApiException {

    public SessionExpiredException() {
        super(HttpStatus.UNAUTHORIZED, "Your session has expired. Please sign in again.");
    }
}
