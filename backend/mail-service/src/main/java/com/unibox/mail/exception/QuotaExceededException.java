package com.unibox.mail.exception;

import org.springframework.http.HttpStatus;

public class QuotaExceededException extends ApiException {

    public QuotaExceededException(int limit) {
        super(
                HttpStatus.TOO_MANY_REQUESTS,
                "You can send up to " + limit + " messages per hour. Please try again later.");
    }
}
