package com.shop.order.domain;

import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/** One line of a quote or an order. */
@Embeddable
public record OrderItem(Long productId, String sku, String name, BigDecimal price, int quantity) {

    public BigDecimal lineTotal() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
