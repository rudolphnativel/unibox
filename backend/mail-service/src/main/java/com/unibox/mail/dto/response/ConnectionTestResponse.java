package com.unibox.mail.dto.response;

/** Errors are short, user-facing explanations; technical details stay in the logs. */
public record ConnectionTestResponse(
        boolean smtpOk, String smtpError, boolean imapOk, String imapError) {}
