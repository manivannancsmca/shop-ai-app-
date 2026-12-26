package com.shop.cart.domain;

import java.math.BigDecimal;

/**
 * Our own small copy of a product, made from product events.
 * So the cart can show names, prices and photos without calling another service.
 * photoId is null if the product has no photo.
 */
public record ProductCopy(Long id, String sku, String name, BigDecimal price, String currency,
                          String status, long version, String photoId) {

    public boolean canBeBought() {
        return status.equals("PUBLISHED");
    }
}
