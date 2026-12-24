package com.shop.productquery.api;

import com.shop.productquery.domain.ProductDocument;

import java.math.BigDecimal;
import java.util.Map;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        String brand,
        String category,
        BigDecimal price,
        String currency,
        Map<String, String> attributes,
        String photoId,
        Long version) { // the admin screen uses it to see if the search is up to date

    public static ProductResponse from(ProductDocument product) {
        return new ProductResponse(
                product.id(),
                product.sku(),
                product.name(),
                product.description(),
                product.brand(),
                product.category(),
                product.price(),
                product.currency(),
                product.attributes(),
                product.photoId(),
                product.productVersion());
    }
}
