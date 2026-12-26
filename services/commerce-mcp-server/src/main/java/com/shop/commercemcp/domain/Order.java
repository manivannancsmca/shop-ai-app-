package com.shop.commercemcp.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * An order as an AI application sees it. There is no address and no name in it, because nobody needs
 * them to answer "Where is my order?".
 * courier and trackingNumber are empty until the order is shipped. Then they are not in the JSON.
 * deliveryTime is there only if the customer chose one, for example "Tuesday, 29 December, 10 am to 1 pm".
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Order(
        Long id,
        String orderNumber,
        String status,
        String statusMeaning,
        Instant statusSince,
        Instant placedAt,
        List<Item> items,
        BigDecimal total,
        String currency,
        @Nullable String courier,
        @Nullable String trackingNumber,
        @Nullable String deliveryTime) {

    public record Item(String name, int quantity) {
    }
}
