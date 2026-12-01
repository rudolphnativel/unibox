package com.unibox.auth.service;

import com.unibox.auth.dto.request.ForgotPasswordRequest;
import com.unibox.auth.dto.request.ResetPasswordRequest;
import com.unibox.auth.entity.TokenPurpose;
import com.unibox.auth.entity.User;
import com.unibox.auth.notification.AccountEmail;
import com.unibox.auth.repository.UserRepository;
import com.unibox.auth.security.PasswordPolicy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class PasswordResetService {

    private static final Logger securityLog = LoggerFactory.getLogger("security");

    private final UserRepository userRepository;
    private final OneTimeTokenService tokenService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final ApplicationEventPublisher events;

    public PasswordResetService(
            UserRepository userRepository,
            OneTimeTokenService tokenService,
            RefreshTokenService refreshTokenService,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy,
            ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.tokenService = tokenService;
        this.refreshTokenService = refreshTokenService;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.events = events;
    }

    /** Sends a reset link to active accounts; does nothing visible for unknown addresses. */
    @Transactional
    public void requestReset(ForgotPasswordRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        userRepository
                .findByEmail(email)
                .filter(User::isActive)
                .ifPresent(
                        user -> {
                            String token = tokenService.issue(user, TokenPurpose.PASSWORD_RESET);
                            events.publishEvent(
                                    new AccountEmail.ResetPassword(user.getEmail(), token));
                            securityLog.info(
                                    "event=password_reset_requested userId={}", user.getId());
                        });
    }

    /**
     * Sets the new password, unlocks the account and signs out every session. A weak password rolls
     * the transaction back, so the link stays usable for another attempt.
     */
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = tokenService.consume(request.token(), TokenPurpose.PASSWORD_RESET);
        passwordPolicy.check(request.newPassword(), user.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.recordSuccessfulLogin();
        refreshTokenService.revokeAll(user);
        events.publishEvent(new AccountEmail.PasswordChanged(user.getEmail()));
        securityLog.info("event=password_reset_completed userId={}", user.getId());
    }
}
