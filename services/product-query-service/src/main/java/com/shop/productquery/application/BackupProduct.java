package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;

import java.math.BigDecimal;
import java.util.Map;

/** A product as product-command-service sends it. */
public record BackupProduct(Long id, String sku, String name, String description, String brand, String category,
                            BigDecimal price, String currency, String status, Map<String, String> attributes,
                            String photoId, Long version) {

    /** The rest of this service knows only ProductDocument. */
    public ProductDocument toDocument() {
        return new ProductDocument(id, version, sku, name, description, brand, category, price, currency,
                status, attributes, photoId, null);
    }
}
