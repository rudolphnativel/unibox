package com.unibox.auth.service;

import com.unibox.auth.config.JwtProperties;
import com.unibox.auth.entity.RefreshToken;
import com.unibox.auth.entity.User;
import com.unibox.auth.exception.SessionExpiredException;
import com.unibox.auth.repository.RefreshTokenRepository;
import com.unibox.auth.security.TokenGenerator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final Logger securityLog = LoggerFactory.getLogger("security");

    private final RefreshTokenRepository repository;
    private final TokenGenerator tokenGenerator;
    private final JwtProperties properties;
    private final Clock clock;

    public RefreshTokenService(
            RefreshTokenRepository repository,
            TokenGenerator tokenGenerator,
            JwtProperties properties,
            Clock clock) {
        this.repository = repository;
        this.tokenGenerator = tokenGenerator;
        this.properties = properties;
        this.clock = clock;
    }

    /** Starts a new token family, typically at login. */
    @Transactional
    public IssuedRefreshToken startFamily(User user) {
        return issue(user, UUID.randomUUID());
    }

    /**
     * Exchanges a refresh token for the next one of its family. Presenting a token that was already
     * used means it was stolen or replayed: the whole family is revoked.
     */
    @Transactional(noRollbackFor = SessionExpiredException.class)
    public Rotation rotate(String rawToken) {
        Instant now = clock.instant();
        RefreshToken current =
                repository
                        .findByTokenHash(tokenGenerator.hash(rawToken))
                        .orElseThrow(SessionExpiredException::new);
        if (current.isSpent()) {
            repository.revokeFamily(current.getFamilyId(), now);
            securityLog.warn(
                    "event=refresh_token_reuse userId={} family={}",
                    current.getUser().getId(),
                    current.getFamilyId());
            throw new SessionExpiredException();
        }
        if (current.isExpiredAt(now)) {
            throw new SessionExpiredException();
        }
        current.markRotated(now);
        User user = current.getUser();
        return new Rotation(user, issue(user, current.getFamilyId()));
    }

    /** Revokes the family of the given token; unknown tokens are ignored. */
    @Transactional
    public void revokeFamilyOf(String rawToken) {
        repository
                .findByTokenHash(tokenGenerator.hash(rawToken))
                .ifPresent(token -> repository.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void revokeAll(User user) {
        repository.revokeAllForUser(user.getId(), clock.instant());
    }

    private IssuedRefreshToken issue(User user, UUID familyId) {
        String raw = tokenGenerator.generate();
        Instant expiresAt = clock.instant().plus(properties.refreshTokenTtl());
        repository.save(new RefreshToken(user, familyId, tokenGenerator.hash(raw), expiresAt));
        return new IssuedRefreshToken(raw, expiresAt);
    }

    public record IssuedRefreshToken(String value, Instant expiresAt) {
        @Override
        public String toString() {
            return "IssuedRefreshToken[expiresAt=" + expiresAt + "]";
        }
    }

    public record Rotation(User user, IssuedRefreshToken next) {}
}
