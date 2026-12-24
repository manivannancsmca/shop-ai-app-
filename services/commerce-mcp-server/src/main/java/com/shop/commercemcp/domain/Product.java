package com.shop.commercemcp.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Map;

/** available is the public number: 0 to 10. averageRating is missing if nobody wrote a review yet. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Product(
        Long id,
        String name,
        String description,
        String brand,
        String category,
        BigDecimal price,
        String currency,
        Map<String, String> attributes,
        int available,
        @Nullable Double averageRating,
        long reviewCount) {
}
