package com.agileflow.gateway.ratelimit;

import com.agileflow.gateway.error.ApiErrorWriter;
import java.net.InetSocketAddress;
import java.time.Clock;
import org.springframework.cloud.gateway.support.ipresolver.XForwardedRemoteAddressResolver;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Limits API calls per client and per minute, with a much lower limit on the login to slow down
 * password guessing. Runs before the token check so refused floods cost nothing downstream.
 */
@Component
@Order(-200) // before Spring Security's WebFilterChainProxy (-100)
public class RateLimitFilter implements WebFilter {

    static final String LOGIN_PATH = "/api/auth/login";
    static final String MESSAGE = "Too many requests, try again later";

    /** Trusts only the last X-Forwarded-For entry: the one added by our own nginx. */
    private final XForwardedRemoteAddressResolver clientResolver = XForwardedRemoteAddressResolver.maxTrustedIndex(1);
    private final FixedWindowRateLimiter limiter;
    private final RateLimitProperties limits;
    private final ApiErrorWriter errors;

    public RateLimitFilter(RateLimitProperties limits, ApiErrorWriter errors, Clock clock) {
        this.limiter = new FixedWindowRateLimiter(clock);
        this.limits = limits;
        this.errors = errors;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        if (!path.startsWith("/api/") || HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(exchange);
        }
        boolean isLogin = HttpMethod.POST.equals(request.getMethod()) && path.equals(LOGIN_PATH);
        String key = (isLogin ? "login:" : "api:") + clientOf(exchange);
        FixedWindowRateLimiter.Decision decision =
                limiter.tryAcquire(key, isLogin ? limits.loginPerMinute() : limits.apiPerMinute());
        if (decision.allowed()) {
            return chain.filter(exchange);
        }
        exchange.getResponse().getHeaders()
                .set(HttpHeaders.RETRY_AFTER, String.valueOf(decision.retryAfterSeconds()));
        return errors.write(exchange, HttpStatus.TOO_MANY_REQUESTS, MESSAGE);
    }

    private String clientOf(ServerWebExchange exchange) {
        InetSocketAddress address = clientResolver.resolve(exchange);
        if (address == null) {
            return "unknown";
        }
        return address.getAddress() != null ? address.getAddress().getHostAddress() : address.getHostString();
    }
}
