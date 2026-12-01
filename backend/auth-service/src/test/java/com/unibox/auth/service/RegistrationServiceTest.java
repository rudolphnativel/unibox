package com.unibox.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unibox.auth.dto.request.RegisterRequest;
import com.unibox.auth.dto.request.VerifyEmailRequest;
import com.unibox.auth.entity.TokenPurpose;
import com.unibox.auth.entity.User;
import com.unibox.auth.exception.WeakPasswordException;
import com.unibox.auth.mapper.UserMapperImpl;
import com.unibox.auth.notification.AccountEmail;
import com.unibox.auth.repository.UserRepository;
import com.unibox.auth.security.PasswordPolicy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    private static final String PASSWORD = "violet-harbour-lantern-42";

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private OneTimeTokenService tokenService;
    @Mock private ApplicationEventPublisher events;

    private RegistrationService service;

    @BeforeEach
    void setUp() {
        service =
                new RegistrationService(
                        userRepository,
                        new UserMapperImpl(),
                        passwordEncoder,
                        new PasswordPolicy(),
                        tokenService,
                        events);
    }

    @Test
    void createsAPendingAccountAndSendsAVerificationEmail() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hashed");
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(tokenService.issue(any(User.class), any())).thenReturn("token");

        service.register(new RegisterRequest("Jane@example.com", PASSWORD));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.getValue().isActive()).isFalse();
        verify(events).publishEvent(new AccountEmail.VerifyEmail("jane@example.com", "token"));
    }

    @Test
    void warnsTheOwnerInsteadOfRevealingAnExistingAccount() {
        User existing = activeUser();
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hashed");
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(existing));

        service.register(new RegisterRequest("jane@example.com", PASSWORD));

        verify(userRepository, never()).save(any());
        verify(events).publishEvent(new AccountEmail.AccountAlreadyExists("jane@example.com"));
    }

    @Test
    void refusesAWeakPasswordBeforeTouchingTheDatabase() {
        assertThatThrownBy(
                        () ->
                                service.register(
                                        new RegisterRequest("jane@example.com", "password1234")))
                .isInstanceOf(WeakPasswordException.class);

        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void activatesTheAccountWithAValidToken() {
        User user = new User();
        when(tokenService.consume("token", TokenPurpose.EMAIL_VERIFICATION)).thenReturn(user);

        service.verifyEmail(new VerifyEmailRequest("token"));

        assertThat(user.isActive()).isTrue();
    }

    private static User activeUser() {
        User user = new User();
        user.setEmail("jane@example.com");
        user.activate();
        return user;
    }
}
