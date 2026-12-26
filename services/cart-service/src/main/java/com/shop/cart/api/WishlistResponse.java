package com.shop.cart.api;

import com.shop.cart.domain.ProductCopy;

import java.math.BigDecimal;
import java.util.List;

public record WishlistResponse(List<WishlistItem> items) {

    public record WishlistItem(Long productId, String name, BigDecimal price, boolean canBeBought, String photoId) {
    }

    public static WishlistResponse from(List<ProductCopy> products) {
        return new WishlistResponse(products.stream()
                .map(product -> new WishlistItem(product.id(), product.name(), product.price(), product.canBeBought(),
                        product.photoId()))
                .toList());
    }
}
