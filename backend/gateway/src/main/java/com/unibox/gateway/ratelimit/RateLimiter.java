package com.unibox.gateway.ratelimit;

import java.time.Duration;

public interface RateLimiter {

    /**
     * Counts one hit for the key and tells whether it stays within the limit for the current
     * window.
     */
    Decision hit(String key, int limit, Duration window);

    record Decision(boolean allowed, long retryAfterSeconds) {

        public static Decision allow() {
            return new Decision(true, 0);
        }
    }
}
