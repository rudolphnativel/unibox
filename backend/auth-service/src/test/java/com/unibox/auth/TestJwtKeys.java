package com.unibox.auth;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Generates a throwaway RSA key pair once per test run, so that no private key is ever committed.
 * Registered through JUnit extension auto-detection: the keys exist before any Spring context
 * starts and are read from {@code application-test.yml} as system properties.
 */
public class TestJwtKeys implements BeforeAllCallback {

    static {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            System.setProperty(
                    "test.jwt.private-key", pem("PRIVATE KEY", pair.getPrivate().getEncoded()));
            System.setProperty(
                    "test.jwt.public-key", pem("PUBLIC KEY", pair.getPublic().getEncoded()));
        } catch (NoSuchAlgorithmException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @Override
    public void beforeAll(ExtensionContext context) {
        // Work is done once, in the static initializer.
    }

    private static String pem(String type, byte[] der) {
        String body =
                Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(der);
        return "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----\n";
    }
}
