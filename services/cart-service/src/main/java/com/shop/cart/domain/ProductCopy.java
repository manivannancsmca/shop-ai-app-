package com.shop.cart.domain;

import java.math.BigDecimal;

/**
 * Our own small copy of a product, made from product events.
 * So the cart can show names and prices without calling another service.
 */
public record ProductCopy(Long id, String sku, String name, BigDecimal price, String currency,
                          String status, long version) {

    public boolean canBeBought() {
        return status.equals("PUBLISHED");
    }
}
