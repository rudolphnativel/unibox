package com.unibox.auth.service;

import com.unibox.auth.config.AuthProperties;
import com.unibox.auth.entity.OneTimeToken;
import com.unibox.auth.entity.TokenPurpose;
import com.unibox.auth.entity.User;
import com.unibox.auth.exception.InvalidTokenException;
import com.unibox.auth.repository.OneTimeTokenRepository;
import com.unibox.auth.security.TokenGenerator;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class OneTimeTokenService {

    private final OneTimeTokenRepository repository;
    private final TokenGenerator tokenGenerator;
    private final AuthProperties properties;
    private final Clock clock;

    public OneTimeTokenService(
            OneTimeTokenRepository repository,
            TokenGenerator tokenGenerator,
            AuthProperties properties,
            Clock clock) {
        this.repository = repository;
        this.tokenGenerator = tokenGenerator;
        this.properties = properties;
        this.clock = clock;
    }

    /** Issues a new token and invalidates the ones previously sent for the same purpose. */
    @Transactional
    public String issue(User user, TokenPurpose purpose) {
        Instant now = clock.instant();
        repository.invalidateActiveTokens(user.getId(), purpose, now);
        String token = tokenGenerator.generate();
        repository.save(
                new OneTimeToken(
                        user, purpose, tokenGenerator.hash(token), now.plus(ttl(purpose))));
        return token;
    }

    /** Marks the token as used and returns its owner, or fails if it cannot be used. */
    @Transactional
    public User consume(String token, TokenPurpose purpose) {
        Instant now = clock.instant();
        OneTimeToken stored =
                repository
                        .findByTokenHashAndPurpose(tokenGenerator.hash(token), purpose)
                        .filter(candidate -> candidate.isUsableAt(now))
                        .orElseThrow(InvalidTokenException::new);
        stored.markUsed(now);
        return stored.getUser();
    }

    private Duration ttl(TokenPurpose purpose) {
        return switch (purpose) {
            case EMAIL_VERIFICATION -> properties.verificationTokenTtl();
            case PASSWORD_RESET -> properties.passwordResetTokenTtl();
        };
    }
}
