package com.unibox.mail.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.unibox.mail.config.MailServiceProperties;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

class CredentialCipherTest {

    private final CredentialCipher cipher =
            new CredentialCipher(
                    new MailServiceProperties(
                            new MailServiceProperties.Jwt("issuer", "audience", "http://unused"),
                            System.getProperty("test.credentials-key"),
                            false,
                            false,
                            Set.of(465),
                            Duration.ofSeconds(5),
                            10));

    private final UUID owner = UUID.randomUUID();

    @Test
    void decryptsWhatItEncrypted() {
        String stored = cipher.encrypt("app-password", owner);

        assertThat(stored).startsWith("v1:").doesNotContain("app-password");
        assertThat(cipher.decrypt(stored, owner)).isEqualTo("app-password");
    }

    @Test
    void usesAFreshIvForEachEncryption() {
        assertThat(cipher.encrypt("same", owner)).isNotEqualTo(cipher.encrypt("same", owner));
    }

    @Test
    void refusesACiphertextMovedToAnotherOwner() {
        String stored = cipher.encrypt("app-password", owner);

        assertThatThrownBy(() -> cipher.decrypt(stored, UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class);
    }
}
