package com.shop.cart.domain;

import java.math.BigDecimal;

/**
 * One line of the cart. The price is only for information. The real price comes from the quote.
 * photoId is null if the product has no photo.
 */
public record CartItem(Long productId, String sku, String name, BigDecimal price, int quantity,
                       boolean canBeBought, String photoId) {
}
