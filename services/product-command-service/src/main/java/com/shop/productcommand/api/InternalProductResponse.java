package com.shop.productcommand.api;

import com.shop.productcommand.domain.Product;

import java.math.BigDecimal;

/** Only what another service needs to sell a product. */
public record InternalProductResponse(Long id, String sku, String name, String category, BigDecimal price,
                                      String currency) {

    public static InternalProductResponse from(Product product) {
        return new InternalProductResponse(
                product.getId(), product.getSku(), product.getName(), product.getCategory().getName(),
                product.getPrice(), product.getCurrency());
    }
}
