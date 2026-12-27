package com.shop.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Tells ai-assistant-service the internet address of the caller. It counts the questions of guests with it.
 * We always write the header again, because a caller could send a wrong address to get more questions.
 */
@Component
public class GuestAddressFilter implements GlobalFilter, Ordered {

    private static final String HEADER = "X-Guest-Address";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        if (route == null || !route.getId().startsWith("assistant")) { // "assistant" and "assistant-questions"
            return chain.filter(exchange);
        }
        String address = exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> headers.set(HEADER, address))
                .build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    /** Run before the call is forwarded. */
    @Override
    public int getOrder() {
        return 0;
    }
}
