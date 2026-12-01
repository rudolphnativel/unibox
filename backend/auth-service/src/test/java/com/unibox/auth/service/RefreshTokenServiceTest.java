package com.unibox.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unibox.auth.config.JwtProperties;
import com.unibox.auth.entity.RefreshToken;
import com.unibox.auth.entity.User;
import com.unibox.auth.exception.SessionExpiredException;
import com.unibox.auth.repository.RefreshTokenRepository;
import com.unibox.auth.security.TokenGenerator;
import com.unibox.auth.service.RefreshTokenService.Rotation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock private RefreshTokenRepository repository;

    private final TokenGenerator generator = new TokenGenerator();
    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        JwtProperties properties =
                new JwtProperties(
                        "unibox-auth",
                        "unibox",
                        "test-1",
                        "unused",
                        "unused",
                        Duration.ofMinutes(10),
                        Duration.ofDays(14),
                        true);
        service =
                new RefreshTokenService(
                        repository, generator, properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void rotatesAValidTokenWithinItsFamily() {
        User user = new User();
        UUID family = UUID.randomUUID();
        RefreshToken current = new RefreshToken(user, family, "hash", NOW.plusSeconds(60));
        when(repository.findByTokenHash(generator.hash("raw"))).thenReturn(Optional.of(current));

        Rotation rotation = service.rotate("raw");

        assertThat(current.isSpent()).isTrue();
        assertThat(rotation.user()).isSameAs(user);
        assertThat(rotation.next().value()).isNotEqualTo("raw");
        assertThat(rotation.next().expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(14)));
    }

    @Test
    void revokesTheWholeFamilyWhenARotatedTokenIsReplayed() {
        UUID family = UUID.randomUUID();
        RefreshToken spent = new RefreshToken(new User(), family, "hash", NOW.plusSeconds(60));
        spent.markRotated(NOW.minusSeconds(5));
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(spent));

        assertThatThrownBy(() -> service.rotate("raw")).isInstanceOf(SessionExpiredException.class);

        verify(repository).revokeFamily(family, NOW);
        verify(repository, never()).save(any());
    }

    @Test
    void refusesAnExpiredToken() {
        RefreshToken expired =
                new RefreshToken(new User(), UUID.randomUUID(), "hash", NOW.minusSeconds(1));
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.rotate("raw")).isInstanceOf(SessionExpiredException.class);
    }
}
