package com.unibox.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.unibox.auth.dto.request.ForgotPasswordRequest;
import com.unibox.auth.dto.request.ResetPasswordRequest;
import com.unibox.auth.entity.TokenPurpose;
import com.unibox.auth.entity.User;
import com.unibox.auth.exception.WeakPasswordException;
import com.unibox.auth.notification.AccountEmail;
import com.unibox.auth.repository.UserRepository;
import com.unibox.auth.security.PasswordPolicy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    private static final String NEW_PASSWORD = "copper-meadow-quartz-91";

    @Mock private UserRepository userRepository;
    @Mock private OneTimeTokenService tokenService;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ApplicationEventPublisher events;

    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service =
                new PasswordResetService(
                        userRepository,
                        tokenService,
                        refreshTokenService,
                        passwordEncoder,
                        new PasswordPolicy(),
                        events);
    }

    @Test
    void sendsALinkToAnActiveAccount() {
        User user = activeUser();
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(tokenService.issue(user, TokenPurpose.PASSWORD_RESET)).thenReturn("token");

        service.requestReset(new ForgotPasswordRequest("Jane@Example.com"));

        verify(events).publishEvent(new AccountEmail.ResetPassword("jane@example.com", "token"));
    }

    @Test
    void staysSilentForUnknownAddresses() {
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        service.requestReset(new ForgotPasswordRequest("ghost@example.com"));

        verifyNoInteractions(tokenService, events);
    }

    @Test
    void changesThePasswordUnlocksAndSignsOutEverywhere() {
        User user = activeUser();
        user.recordFailedLogin(Instant.now().plusSeconds(600), 1);
        when(tokenService.consume("token", TokenPurpose.PASSWORD_RESET)).thenReturn(user);
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn("new-hash");

        service.resetPassword(new ResetPasswordRequest("token", NEW_PASSWORD));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        assertThat(user.isLockedAt(Instant.now())).isFalse();
        verify(refreshTokenService).revokeAll(user);
        verify(events).publishEvent(new AccountEmail.PasswordChanged("jane@example.com"));
    }

    @Test
    void keepsTheOldPasswordWhenTheNewOneIsWeak() {
        User user = activeUser();
        when(tokenService.consume("token", TokenPurpose.PASSWORD_RESET)).thenReturn(user);

        assertThatThrownBy(
                        () ->
                                service.resetPassword(
                                        new ResetPasswordRequest("token", "password1234")))
                .isInstanceOf(WeakPasswordException.class);

        assertThat(user.getPasswordHash()).isEqualTo("old-hash");
        verify(refreshTokenService, never()).revokeAll(any());
    }

    private static User activeUser() {
        User user = new User();
        user.setEmail("jane@example.com");
        user.setPasswordHash("old-hash");
        user.activate();
        return user;
    }
}
