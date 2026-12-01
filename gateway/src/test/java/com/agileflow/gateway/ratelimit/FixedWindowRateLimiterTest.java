package com.agileflow.gateway.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class FixedWindowRateLimiterTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-01T10:00:15Z"));
    private final FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(clock);

    @Test
    void allowsCallsUpToTheLimitThenRefuses() {
        assertThat(limiter.tryAcquire("login:1.2.3.4", 3).allowed()).isTrue();
        assertThat(limiter.tryAcquire("login:1.2.3.4", 3).allowed()).isTrue();
        assertThat(limiter.tryAcquire("login:1.2.3.4", 3).allowed()).isTrue();

        FixedWindowRateLimiter.Decision refused = limiter.tryAcquire("login:1.2.3.4", 3);

        assertThat(refused.allowed()).isFalse();
        assertThat(refused.retryAfterSeconds()).isEqualTo(45);
    }

    @Test
    void countsEachClientSeparately() {
        limiter.tryAcquire("login:1.2.3.4", 1);

        assertThat(limiter.tryAcquire("login:1.2.3.4", 1).allowed()).isFalse();
        assertThat(limiter.tryAcquire("login:5.6.7.8", 1).allowed()).isTrue();
    }

    @Test
    void startsAgainInTheNextWindow() {
        limiter.tryAcquire("api:1.2.3.4", 1);
        assertThat(limiter.tryAcquire("api:1.2.3.4", 1).allowed()).isFalse();

        clock.advance(Duration.ofSeconds(45));

        assertThat(limiter.tryAcquire("api:1.2.3.4", 1).allowed()).isTrue();
    }

    @Test
    void retryAfterIsAtLeastOneSecond() {
        clock.set(Instant.parse("2026-12-01T10:00:59.900Z"));
        limiter.tryAcquire("api:1.2.3.4", 1);

        assertThat(limiter.tryAcquire("api:1.2.3.4", 1).retryAfterSeconds()).isEqualTo(1);
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        void set(Instant instant) {
            now = instant;
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
