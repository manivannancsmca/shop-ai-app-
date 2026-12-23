package com.shop.order.application;

import java.math.BigDecimal;

/** What product-command-service tells us about a product. */
public record ProductInfo(Long id, String sku, String name, BigDecimal price, String currency) {
}
