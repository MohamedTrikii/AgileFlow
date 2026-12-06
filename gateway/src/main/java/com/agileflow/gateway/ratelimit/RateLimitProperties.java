package com.agileflow.gateway.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code agileflow.rate-limit.*}: calls allowed per client and per minute. */
@ConfigurationProperties(prefix = "agileflow.rate-limit")
public record RateLimitProperties(int loginPerMinute, int apiPerMinute) {

    public RateLimitProperties {
        if (loginPerMinute < 1 || apiPerMinute < 1) {
            throw new IllegalArgumentException("Rate limits must be at least 1 call per minute");
        }
    }
}
