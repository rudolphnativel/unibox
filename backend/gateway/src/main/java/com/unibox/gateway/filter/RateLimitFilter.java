package com.unibox.gateway.filter;

import com.unibox.gateway.properties.GatewayProperties;
import com.unibox.gateway.ratelimit.RateLimiter;
import com.unibox.gateway.ratelimit.RateLimiter.Decision;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Limits requests per client address: strictly on endpoints that guess or send something (login,
 * registration, password reset), loosely on the rest of the API.
 */
public class RateLimitFilter extends OncePerRequestFilter implements Ordered {

    /** Runs before Spring Security (order -100) so that rejected requests stay cheap. */
    static final int ORDER = -110;

    @Override
    public int getOrder() {
        return ORDER;
    }

    private static final Logger securityLog = LoggerFactory.getLogger("security");

    private static final Set<String> SENSITIVE_PATHS =
            Set.of(
                    "/api/v1/auth/login",
                    "/api/v1/auth/register",
                    "/api/v1/auth/forgot-password",
                    "/api/v1/auth/reset-password",
                    "/api/v1/auth/verify-email");

    private final RateLimiter rateLimiter;
    private final GatewayProperties.RateLimit limits;

    public RateLimitFilter(RateLimiter rateLimiter, GatewayProperties properties) {
        this.rateLimiter = rateLimiter;
        this.limits = properties.rateLimit();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/")
                || "OPTIONS".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String client = request.getRemoteAddr();
        boolean sensitive = SENSITIVE_PATHS.contains(request.getRequestURI());
        Decision decision =
                sensitive
                        ? rateLimiter.hit(
                                "sensitive:" + client, limits.sensitivePerWindow(), limits.window())
                        : rateLimiter.hit(
                                "api:" + client, limits.defaultPerWindow(), limits.window());

        if (decision.allowed()) {
            chain.doFilter(request, response);
            return;
        }
        securityLog.warn(
                "event=rate_limited path={} sensitive={}", request.getRequestURI(), sensitive);
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(decision.retryAfterSeconds()));
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter()
                .write(
                        """
                        {"type":"about:blank","title":"Too Many Requests","status":429,\
                        "detail":"Too many requests. Please try again later."}\
                        """);
    }
}
