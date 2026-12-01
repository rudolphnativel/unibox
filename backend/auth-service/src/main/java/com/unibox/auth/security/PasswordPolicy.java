package com.unibox.auth.security;

import com.unibox.auth.exception.WeakPasswordException;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Length-based policy following NIST SP 800-63B: no composition rules, but known common passwords
 * and passwords built from the email address are refused.
 */
@Component
public class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 128;

    private final Set<String> commonPasswords;

    public PasswordPolicy() {
        this.commonPasswords = loadCommonPasswords();
    }

    public void check(String password, String email) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            throw new WeakPasswordException(
                    "The password must contain between "
                            + MIN_LENGTH
                            + " and "
                            + MAX_LENGTH
                            + " characters.");
        }
        String lowered = password.toLowerCase(Locale.ROOT);
        if (commonPasswords.contains(lowered)) {
            throw new WeakPasswordException("This password is too common.");
        }
        String localPart = email == null ? "" : email.split("@", 2)[0].toLowerCase(Locale.ROOT);
        if (localPart.length() >= 4 && lowered.contains(localPart)) {
            throw new WeakPasswordException("The password must not contain your email address.");
        }
    }

    private static Set<String> loadCommonPasswords() {
        ClassPathResource resource = new ClassPathResource("security/common-passwords.txt");
        try (InputStream input = resource.getInputStream();
                BufferedReader reader =
                        new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            return reader.lines()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .map(line -> line.toLowerCase(Locale.ROOT))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot load the common password list", exception);
        }
    }
}
