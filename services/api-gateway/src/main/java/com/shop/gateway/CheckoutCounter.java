package com.shop.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Counts how often the checkout works and how often it fails. We count here and not in order-service,
 * because the gateway also sees it when a service is too slow or does not run.
 * The numbers are only in the memory, so they start at 0 after a restart.
 */
@Component
public class CheckoutCounter implements GlobalFilter, Ordered {

    private record Try(Instant time, boolean failed) {
    }

    public record Checkouts(int total, int failed) {
    }

    private final List<Try> tries = new ArrayList<>();
    private final Duration countLast;

    public CheckoutCounter(@Value("${checkout.count-last}") Duration countLast) {
        this.countLast = countLast;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!isCheckout(exchange)) {
            return chain.filter(exchange);
        }
        return chain.filter(exchange)
                .doOnSuccess(nothing -> add(isServerError(exchange.getResponse().getStatusCode())))
                .doOnError(error -> add(true)); // no answer: the service is too slow or does not run
    }

    /** The three steps of a checkout: the price, the order and the payment. */
    private boolean isCheckout(ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        boolean isStep = path.equals("/api/quotes") || path.equals("/api/orders")
                || path.startsWith("/api/payments/orders/") && path.endsWith("/start");
        return isStep && exchange.getRequest().getMethod() == HttpMethod.POST;
    }

    /** "Sold out" (409) is a normal answer. Only 500 and higher is our mistake. */
    private boolean isServerError(HttpStatusCode status) {
        return status != null && status.is5xxServerError();
    }

    private synchronized void add(boolean failed) {
        removeOld();
        tries.add(new Try(Instant.now(), failed));
    }

    public synchronized Checkouts count() {
        removeOld();
        int failed = (int) tries.stream().filter(Try::failed).count();
        return new Checkouts(tries.size(), failed);
    }

    private void removeOld() {
        Instant oldest = Instant.now().minus(countLast);
        tries.removeIf(oneTry -> oneTry.time().isBefore(oldest));
    }

    /** Run around all the other filters, so we see the final answer. */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
