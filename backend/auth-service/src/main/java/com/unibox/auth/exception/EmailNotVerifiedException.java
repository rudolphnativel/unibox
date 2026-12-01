package com.unibox.auth.exception;

import org.springframework.http.HttpStatus;

/** Only raised after a correct password, so it reveals nothing to someone without one. */
public class EmailNotVerifiedException extends ApiException {

    public EmailNotVerifiedException() {
        super(HttpStatus.FORBIDDEN, "Please confirm your email address before signing in.");
    }
}
