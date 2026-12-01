package com.unibox.auth.exception;

import org.springframework.http.HttpStatus;

/** Same message for unknown accounts, wrong passwords and locked accounts. */
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    }
}
