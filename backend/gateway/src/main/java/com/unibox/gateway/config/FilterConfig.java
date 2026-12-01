package com.unibox.gateway.config;

import com.unibox.gateway.filter.CorrelationIdFilter;
import com.unibox.gateway.filter.RateLimitFilter;
import com.unibox.gateway.properties.GatewayProperties;
import com.unibox.gateway.ratelimit.RateLimiter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
public class FilterConfig {

    @Bean
    CorrelationIdFilter correlationIdFilter() {
        return new CorrelationIdFilter();
    }

    @Bean
    RateLimitFilter rateLimitFilter(RateLimiter rateLimiter, GatewayProperties properties) {
        return new RateLimitFilter(rateLimiter, properties);
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
