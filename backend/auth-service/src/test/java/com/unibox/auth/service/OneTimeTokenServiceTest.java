package com.unibox.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unibox.auth.config.AuthProperties;
import com.unibox.auth.entity.OneTimeToken;
import com.unibox.auth.entity.TokenPurpose;
import com.unibox.auth.entity.User;
import com.unibox.auth.exception.InvalidTokenException;
import com.unibox.auth.repository.OneTimeTokenRepository;
import com.unibox.auth.security.TokenGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class OneTimeTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock private OneTimeTokenRepository repository;

    private final TokenGenerator generator = new TokenGenerator();
    private OneTimeTokenService service;

    @BeforeEach
    void setUp() {
        AuthProperties properties =
                new AuthProperties(
                        URI.create("http://localhost:4200"),
                        "no-reply@unibox.test",
                        Duration.ofMinutes(30),
                        Duration.ofMinutes(30),
                        5,
                        Duration.ofMinutes(15));
        service =
                new OneTimeTokenService(
                        repository, generator, properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void storesOnlyTheHashAndInvalidatesPreviousTokens() {
        User user = new User();

        String token = service.issue(user, TokenPurpose.EMAIL_VERIFICATION);

        ArgumentCaptor<OneTimeToken> saved = ArgumentCaptor.forClass(OneTimeToken.class);
        verify(repository).save(saved.capture());
        verify(repository)
                .invalidateActiveTokens(user.getId(), TokenPurpose.EMAIL_VERIFICATION, NOW);
        assertThat(saved.getValue().isUsableAt(NOW.plus(Duration.ofMinutes(29)))).isTrue();
        assertThat(saved.getValue().isUsableAt(NOW.plus(Duration.ofMinutes(31)))).isFalse();
        assertThat(token).isNotBlank();
    }

    @Test
    void consumesAValidTokenOnce() {
        User user = new User();
        OneTimeToken stored =
                new OneTimeToken(
                        user, TokenPurpose.EMAIL_VERIFICATION, "hash", NOW.plusSeconds(60));
        when(repository.findByTokenHashAndPurpose(any(), any())).thenReturn(Optional.of(stored));

        assertThat(service.consume("token", TokenPurpose.EMAIL_VERIFICATION)).isSameAs(user);
        assertThat(stored.isUsableAt(NOW)).isFalse();
    }

    @Test
    void rejectsAnExpiredToken() {
        OneTimeToken expired =
                new OneTimeToken(
                        new User(), TokenPurpose.EMAIL_VERIFICATION, "hash", NOW.minusSeconds(1));
        when(repository.findByTokenHashAndPurpose(any(), any())).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.consume("token", TokenPurpose.EMAIL_VERIFICATION))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void rejectsAnUnknownToken() {
        when(repository.findByTokenHashAndPurpose(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consume("token", TokenPurpose.PASSWORD_RESET))
                .isInstanceOf(InvalidTokenException.class);
    }
}
