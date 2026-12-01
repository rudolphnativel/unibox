package com.unibox.mail.model;

/** NONE is only accepted when insecure transport is explicitly allowed (local development). */
public enum TransportSecurity {
    SSL,
    STARTTLS,
    NONE
}
