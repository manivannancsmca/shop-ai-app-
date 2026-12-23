package com.shop.productcommand.api;

import com.shop.productcommand.domain.Product;

import java.math.BigDecimal;

/** Only what another service needs to sell a product. */
public record InternalProductResponse(Long id, String sku, String name, BigDecimal price, String currency) {

    public static InternalProductResponse from(Product product) {
        return new InternalProductResponse(
                product.getId(), product.getSku(), product.getName(), product.getPrice(), product.getCurrency());
    }
}
