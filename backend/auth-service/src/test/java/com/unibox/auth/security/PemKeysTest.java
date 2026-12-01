package com.unibox.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

class PemKeysTest {

    private static String privatePem;
    private static String publicPem;

    @BeforeAll
    static void generateKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();
        privatePem = pem("PRIVATE KEY", pair.getPrivate().getEncoded());
        publicPem = pem("PUBLIC KEY", pair.getPublic().getEncoded());
    }

    @Test
    void readsAMatchingKeyPairFromPemText() {
        RSAPrivateCrtKey privateKey = (RSAPrivateCrtKey) PemKeys.privateKey(privatePem);
        RSAPublicKey publicKey = PemKeys.publicKey(publicPem);

        assertThat(privateKey.getModulus()).isEqualTo(publicKey.getModulus());
    }

    @Test
    void readsAKeyFromAFileLocation(@TempDir Path directory) throws Exception {
        Path file = Files.writeString(directory.resolve("public.pem"), publicPem);

        assertThat(PemKeys.publicKey("file:" + file)).isEqualTo(PemKeys.publicKey(publicPem));
    }

    @Test
    void refusesAPemBlockOfTheWrongType() {
        assertThatThrownBy(() -> PemKeys.privateKey(publicPem))
                .isInstanceOf(IllegalStateException.class);
    }

    private static String pem(String type, byte[] der) {
        String body =
                Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(der);
        return "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----\n";
    }
}
