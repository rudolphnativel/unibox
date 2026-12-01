package com.unibox.gateway.ratelimit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

/**
 * Fixed-window counter shared by every gateway replica through Redis.
 *
 * <p>If Redis is unavailable the request is let through and the failure is logged: the auth service
 * keeps its own lockout, so availability is preferred here (see ADR-0005).
 */
@Component
public class RedisRateLimiter implements RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RedisRateLimiter.class);

    private static final RedisScript<Long> INCREMENT =
            RedisScript.of(
                    """
                    local count = redis.call('INCR', KEYS[1])
                    if count == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]) end
                    return count
                    """,
                    Long.class);

    private final StringRedisTemplate redis;
    private final Clock clock;

    public RedisRateLimiter(StringRedisTemplate redis, Clock clock) {
        this.redis = redis;
        this.clock = clock;
    }

    @Override
    public Decision hit(String key, int limit, Duration window) {
        long windowMillis = window.toMillis();
        long now = clock.millis();
        long windowIndex = now / windowMillis;
        String redisKey = "rate:" + key + ":" + windowIndex;
        try {
            Long count = redis.execute(INCREMENT, List.of(redisKey), Long.toString(windowMillis));
            if (count != null && count > limit) {
                long remainingMillis = (windowIndex + 1) * windowMillis - now;
                return new Decision(false, Math.max(1, (remainingMillis + 999) / 1000));
            }
            return Decision.allow();
        } catch (DataAccessException exception) {
            log.warn("Rate limiting skipped, Redis unavailable: {}", exception.getMessage());
            return Decision.allow();
        }
    }
}
