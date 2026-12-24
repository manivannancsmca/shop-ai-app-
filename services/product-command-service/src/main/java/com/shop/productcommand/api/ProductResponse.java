package com.shop.productcommand.api;

import com.shop.productcommand.domain.Product;

import java.math.BigDecimal;
import java.util.Map;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        String brand,
        Long categoryId,
        String category,
        BigDecimal price,
        String currency,
        String status,
        Map<String, String> attributes,
        String photoId,
        Long version) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getBrand(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getPrice(),
                product.getCurrency(),
                product.getStatus().name(),
                product.getAttributes(),
                product.getPhotoId(),
                product.getVersion());
    }
}
