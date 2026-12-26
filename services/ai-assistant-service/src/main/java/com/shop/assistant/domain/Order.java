package com.shop.assistant.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** An order of the customer. courier and trackingNumber are null until the order is shipped. deliveryTime is null if the customer chose none. */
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
        String courier,
        String trackingNumber,
        String deliveryTime) {

    public record Item(String name, int quantity) {
    }
}
