package com.shop.order.application;

/** What inventory-service tells us about the stock of a product. */
public record StockInfo(Long productId, int available) {
}
