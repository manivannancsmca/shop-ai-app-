package com.shop.commercemcp.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * An offer that the customer can accept on our website. It is not an order.
 * If the shop cannot make the offer, only "problem" is set, with a text for the customer.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PreparedOrder(
        @Nullable String quoteId,
        @Nullable BigDecimal total,
        @Nullable String currency,
        @Nullable Instant expiresAt,
        @Nullable String problem) {

    public static PreparedOrder withProblem(String problem) {
        return new PreparedOrder(null, null, null, null, problem);
    }
}
