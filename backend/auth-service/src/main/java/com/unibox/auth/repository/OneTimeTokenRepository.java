package com.unibox.auth.repository;

import com.unibox.auth.entity.OneTimeToken;
import com.unibox.auth.entity.TokenPurpose;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OneTimeTokenRepository extends JpaRepository<OneTimeToken, UUID> {

    Optional<OneTimeToken> findByTokenHashAndPurpose(String tokenHash, TokenPurpose purpose);

    @Modifying
    @Query(
            """
            update OneTimeToken t set t.usedAt = :now
            where t.user.id = :userId and t.purpose = :purpose and t.usedAt is null
            """)
    int invalidateActiveTokens(
            @Param("userId") UUID userId,
            @Param("purpose") TokenPurpose purpose,
            @Param("now") Instant now);
}
