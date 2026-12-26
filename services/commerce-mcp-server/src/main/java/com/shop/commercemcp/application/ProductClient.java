package com.shop.commercemcp.application;

import com.shop.commercemcp.domain.Product;

import java.math.BigDecimal;
import java.util.List;

public interface ProductClient {

    /** Every value can be null. Then it is not used. */
    List<Product> findProducts(String text, String category, BigDecimal maxPrice);

    /** Products that an admin connected with this one. Empty if there are none. */
    List<Product> findMatches(Long productId);
}
