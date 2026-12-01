package com.unibox.mail;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Generates the credentials encryption key once per test run, so that no key is committed.
 * Registered through JUnit extension auto-detection and read by {@code application-test.yml}.
 */
public class TestSecrets implements BeforeAllCallback {

    static {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        System.setProperty("test.credentials-key", Base64.getEncoder().encodeToString(key));
    }

    @Override
    public void beforeAll(ExtensionContext context) {
        // Work is done once, in the static initializer.
    }
}
