package com.shop.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Set;

/**
 * When Redis is down, Spring's rate limiter lets every call through. That is good for normal
 * shopping, but not for login: somebody could try thousands of passwords. So we refuse login then.
 */
@Component
public class LoginNeedsRedisFilter implements GlobalFilter, Ordered {

    private static final Set<String> PROTECTED = Set.of("/api/auth/login", "/api/auth/register",
            "/api/auth/forgot-password", "/api/auth/reset-password");

    private final ReactiveStringRedisTemplate redis;

    public LoginNeedsRedisFilter(ReactiveStringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (!PROTECTED.contains(path)) {
            return chain.filter(exchange);
        }
        // Any small question is enough to see if Redis answers
        return redis.hasKey("is-redis-there")
                .onErrorMap(error -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Login is not possible now.", error))
                .then(chain.filter(exchange));
    }

    /** Run before the call is forwarded. */
    @Override
    public int getOrder() {
        return 0;
    }
}
