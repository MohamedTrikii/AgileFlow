package com.agileflow.gateway.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts calls per key in fixed one-minute windows, in memory. Enough for a single gateway
 * instance; several instances would need a shared store (Redis).
 */
public class FixedWindowRateLimiter {

    static final Duration WINDOW = Duration.ofMinutes(1);
    /** Above this many tracked keys, finished windows are dropped so memory stays bounded. */
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Counts one call for {@code key}; refuses it when {@code limit} calls were already made in this window. */
    public Decision tryAcquire(String key, int limit) {
        Instant now = clock.instant();
        Instant windowStart = now.truncatedTo(ChronoUnit.MINUTES);
        Window window = windows.compute(key, (k, current) ->
                current == null || !current.start().equals(windowStart)
                        ? new Window(windowStart, 1)
                        : new Window(windowStart, current.count() + 1));
        dropFinishedWindowsIfLarge(windowStart);
        if (window.count() <= limit) {
            return Decision.ALLOWED;
        }
        return Decision.refused(Duration.between(now, windowStart.plus(WINDOW)));
    }

    private void dropFinishedWindowsIfLarge(Instant currentStart) {
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> w.start().isBefore(currentStart));
        }
    }

    private record Window(Instant start, int count) {}

    /** Whether a call may go on and, if not, how long the client should wait. */
    public record Decision(boolean allowed, Duration retryAfter) {

        static final Decision ALLOWED = new Decision(true, Duration.ZERO);

        static Decision refused(Duration retryAfter) {
            return new Decision(false, retryAfter);
        }

        /** Whole seconds to wait, at least 1, for the {@code Retry-After} header. */
        public long retryAfterSeconds() {
            return Math.max(1, (retryAfter.toMillis() + 999) / 1000);
        }
    }
}
