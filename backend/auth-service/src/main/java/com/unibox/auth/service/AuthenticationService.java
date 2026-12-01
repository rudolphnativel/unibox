package com.unibox.auth.service;

import com.unibox.auth.config.AuthProperties;
import com.unibox.auth.dto.internal.IssuedTokens;
import com.unibox.auth.dto.request.LoginRequest;
import com.unibox.auth.entity.User;
import com.unibox.auth.exception.EmailNotVerifiedException;
import com.unibox.auth.exception.InvalidCredentialsException;
import com.unibox.auth.exception.SessionExpiredException;
import com.unibox.auth.repository.UserRepository;
import com.unibox.auth.security.AccessTokenIssuer;
import com.unibox.auth.security.AccessTokenIssuer.AccessToken;
import com.unibox.auth.service.RefreshTokenService.IssuedRefreshToken;
import com.unibox.auth.service.RefreshTokenService.Rotation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthenticationService {

    private static final Logger securityLog = LoggerFactory.getLogger("security");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokenIssuer;
    private final RefreshTokenService refreshTokenService;
    private final AuthProperties properties;
    private final Clock clock;
    private final String dummyHash;

    public AuthenticationService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AccessTokenIssuer accessTokenIssuer,
            RefreshTokenService refreshTokenService,
            AuthProperties properties,
            Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenService = refreshTokenService;
        this.properties = properties;
        this.clock = clock;
        // Compared against when the account does not exist, so that both cases cost the same.
        this.dummyHash = passwordEncoder.encode("unibox-timing-equaliser");
    }

    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public IssuedTokens login(LoginRequest request) {
        Instant now = clock.instant();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Optional<User> found = userRepository.findByEmail(email);

        if (found.isEmpty()) {
            passwordEncoder.matches(request.password(), dummyHash);
            securityLog.info("event=login_failed reason=unknown_account");
            throw new InvalidCredentialsException();
        }
        User user = found.get();
        if (user.isLockedAt(now)) {
            passwordEncoder.matches(request.password(), dummyHash);
            securityLog.warn("event=login_failed reason=locked userId={}", user.getId());
            throw new InvalidCredentialsException();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.recordFailedLogin(
                    now.plus(properties.lockDuration()), properties.maxFailedLogins());
            securityLog.warn(
                    "event=login_failed reason=bad_password userId={} attempts={}",
                    user.getId(),
                    user.getFailedLoginAttempts());
            throw new InvalidCredentialsException();
        }
        if (!user.isActive()) {
            throw new EmailNotVerifiedException();
        }

        user.recordSuccessfulLogin();
        securityLog.info("event=login_succeeded userId={}", user.getId());
        return tokensFor(user, refreshTokenService.startFamily(user));
    }

    @Transactional(noRollbackFor = SessionExpiredException.class)
    public IssuedTokens refresh(String refreshToken) {
        Rotation rotation = refreshTokenService.rotate(refreshToken);
        return tokensFor(rotation.user(), rotation.next());
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revokeFamilyOf(refreshToken);
    }

    private IssuedTokens tokensFor(User user, IssuedRefreshToken refresh) {
        AccessToken access = accessTokenIssuer.issue(user.getId());
        long expiresIn = Duration.between(clock.instant(), access.expiresAt()).toSeconds();
        return new IssuedTokens(access.value(), expiresIn, refresh.value(), refresh.expiresAt());
    }
}
