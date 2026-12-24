package com.shop.assistant.application;

import com.shop.assistant.domain.Product;

import java.math.BigDecimal;
import java.util.List;

/** Finds products in our other services. */
public interface ProductClient {

    /** Every value can be null. Then it is not used. */
    List<Product> findProducts(String text, String category, BigDecimal maxPrice);
}
