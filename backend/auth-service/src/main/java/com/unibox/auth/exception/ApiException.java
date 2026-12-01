package com.unibox.auth.exception;

import org.springframework.http.HttpStatus;

/**
 * Business error with a message that is safe to show to API clients.
 *
 * <p>Never put internal details (SQL, stack traces, secrets) in the message.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
