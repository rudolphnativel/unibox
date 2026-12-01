package com.unibox.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unibox.auth.config.AuthProperties;
import com.unibox.auth.dto.internal.IssuedTokens;
import com.unibox.auth.dto.request.LoginRequest;
import com.unibox.auth.entity.User;
import com.unibox.auth.exception.EmailNotVerifiedException;
import com.unibox.auth.exception.InvalidCredentialsException;
import com.unibox.auth.repository.UserRepository;
import com.unibox.auth.security.AccessTokenIssuer;
import com.unibox.auth.security.AccessTokenIssuer.AccessToken;
import com.unibox.auth.service.RefreshTokenService.IssuedRefreshToken;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthenticationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final String PASSWORD = "violet-harbour-lantern-42";

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AccessTokenIssuer accessTokenIssuer;
    @Mock private RefreshTokenService refreshTokenService;

    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("dummy-hash");
        AuthProperties properties =
                new AuthProperties(
                        URI.create("http://localhost:4200"),
                        "no-reply@unibox.test",
                        Duration.ofMinutes(30),
                        Duration.ofMinutes(30),
                        3,
                        Duration.ofMinutes(15));
        service =
                new AuthenticationService(
                        userRepository,
                        passwordEncoder,
                        accessTokenIssuer,
                        refreshTokenService,
                        properties,
                        Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void checksADummyHashForUnknownAccountsToHideTheirAbsence() {
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("Ghost@example.com", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches(PASSWORD, "dummy-hash");
    }

    @Test
    void locksTheAccountAfterTooManyWrongPasswords() {
        User user = activeUser();
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(eq("wrong"), eq("stored-hash"))).thenReturn(false);

        for (int attempt = 0; attempt < 3; attempt++) {
            assertThatThrownBy(() -> service.login(new LoginRequest("jane@example.com", "wrong")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        assertThat(user.isLockedAt(NOW)).isTrue();
    }

    @Test
    void refusesALockedAccountEvenWithTheRightPassword() {
        User user = activeUser();
        user.recordFailedLogin(NOW.plusSeconds(60), 1);
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, "stored-hash")).thenReturn(true);

        assertThatThrownBy(() -> service.login(new LoginRequest("jane@example.com", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(refreshTokenService, never()).startFamily(any());
    }

    @Test
    void asksToConfirmTheEmailOnlyAfterACorrectPassword() {
        User user = new User();
        user.setEmail("jane@example.com");
        user.setPasswordHash("stored-hash");
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, "stored-hash")).thenReturn(true);

        assertThatThrownBy(() -> service.login(new LoginRequest("jane@example.com", PASSWORD)))
                .isInstanceOf(EmailNotVerifiedException.class);
    }

    @Test
    void issuesTokensAndResetsTheFailureCounter() {
        User user = activeUser();
        user.recordFailedLogin(NOW.minusSeconds(1), 10);
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, "stored-hash")).thenReturn(true);
        when(accessTokenIssuer.issue(any()))
                .thenReturn(new AccessToken("access", NOW.plus(Duration.ofMinutes(10))));
        when(refreshTokenService.startFamily(user))
                .thenReturn(new IssuedRefreshToken("refresh", NOW.plus(Duration.ofDays(14))));

        IssuedTokens tokens = service.login(new LoginRequest("jane@example.com", PASSWORD));

        assertThat(tokens.accessToken()).isEqualTo("access");
        assertThat(tokens.accessTokenExpiresIn()).isEqualTo(600);
        assertThat(tokens.refreshToken()).isEqualTo("refresh");
        assertThat(user.getFailedLoginAttempts()).isZero();
    }

    private static User activeUser() {
        User user = new User();
        user.setEmail("jane@example.com");
        user.setPasswordHash("stored-hash");
        user.activate();
        return user;
    }
}
