package com.unibox.auth.security;

import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/** Reads RSA keys from PEM text or from a resource location holding PEM text. */
public final class PemKeys {

    private static final String PEM_PREFIX = "-----BEGIN";

    private PemKeys() {}

    public static RSAPrivateKey privateKey(String pemOrLocation) {
        byte[] der = decode(read(pemOrLocation), "PRIVATE KEY");
        try {
            return (RSAPrivateKey)
                    KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (GeneralSecurityException | ClassCastException exception) {
            throw new IllegalStateException("Invalid RSA private key (PKCS#8 expected)", exception);
        }
    }

    public static RSAPublicKey publicKey(String pemOrLocation) {
        byte[] der = decode(read(pemOrLocation), "PUBLIC KEY");
        try {
            return (RSAPublicKey)
                    KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
        } catch (GeneralSecurityException | ClassCastException exception) {
            throw new IllegalStateException("Invalid RSA public key (X.509 expected)", exception);
        }
    }

    private static String read(String pemOrLocation) {
        String value = pemOrLocation.strip();
        if (value.startsWith(PEM_PREFIX)) {
            return value;
        }
        Resource resource = new DefaultResourceLoader().getResource(value);
        try (InputStream input = resource.getInputStream()) {
            return new String(input.readAllBytes(), StandardCharsets.US_ASCII);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read key from " + value, exception);
        }
    }

    private static byte[] decode(String pem, String type) {
        String begin = "-----BEGIN " + type + "-----";
        String end = "-----END " + type + "-----";
        int start = pem.indexOf(begin);
        int stop = pem.indexOf(end);
        if (start < 0 || stop < start) {
            throw new IllegalStateException("Expected a PEM block of type " + type);
        }
        String body = pem.substring(start + begin.length(), stop).replaceAll("\\s", "");
        return Base64.getDecoder().decode(body);
    }
}
