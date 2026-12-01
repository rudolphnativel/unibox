package com.unibox.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TokenGeneratorTest {

    private final TokenGenerator generator = new TokenGenerator();

    @Test
    void generatesUrlSafeTokensOf256Bits() {
        String token = generator.generate();

        assertThat(token).hasSize(43).matches("[A-Za-z0-9_-]+");
    }

    @Test
    void generatesDifferentTokens() {
        assertThat(generator.generate()).isNotEqualTo(generator.generate());
    }

    @Test
    void hashesDeterministicallyWithoutKeepingTheToken() {
        String token = generator.generate();

        assertThat(generator.hash(token))
                .isEqualTo(generator.hash(token))
                .hasSize(64)
                .doesNotContain(token);
    }
}
