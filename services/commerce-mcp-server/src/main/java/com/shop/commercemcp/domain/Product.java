package com.shop.commercemcp.domain;

import java.math.BigDecimal;
import java.util.Map;

/** available is the public number: 0 to 10. */
public record Product(
        Long id,
        String name,
        String description,
        String brand,
        String category,
        BigDecimal price,
        String currency,
        Map<String, String> attributes,
        int available) {
}
