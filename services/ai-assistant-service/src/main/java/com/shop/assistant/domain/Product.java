package com.shop.assistant.domain;

import java.math.BigDecimal;
import java.util.Map;

/** A product the assistant found. available is the public number: 0 to 10. */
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
