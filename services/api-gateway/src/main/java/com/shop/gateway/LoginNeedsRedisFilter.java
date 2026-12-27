package com.shop.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * When Redis is down, Spring's rate limiter lets every call through. That is good for normal
 * shopping, but not for login: somebody could try thousands of passwords. So we refuse login then,
 * and all other addresses of the route "login" in application.yml, for example to change the password.
 */
@Component
public class LoginNeedsRedisFilter implements GlobalFilter, Ordered {

    private final ReactiveStringRedisTemplate redis;

    public LoginNeedsRedisFilter(ReactiveStringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // We do not compare the address: somebody can write "login" as "%6Cogin"
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        if (route == null || !route.getId().equals("login")) {
            return chain.filter(exchange);
        }
        // Any small question is enough to see if Redis answers
        return redis.hasKey("is-redis-there")
                .onErrorMap(error -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Nothing with a password is possible now.", error))
                .then(chain.filter(exchange));
    }

    /** Run before the call is forwarded. */
    @Override
    public int getOrder() {
        return 0;
    }
}
