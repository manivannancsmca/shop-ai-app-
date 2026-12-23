package com.shop.inventory.api;

import com.shop.inventory.domain.StockItem;

public record StockResponse(Long productId, String sku, String name, int available, int reserved) {

    public static StockResponse from(StockItem stockItem) {
        return new StockResponse(
                stockItem.getProductId(),
                stockItem.getSku(),
                stockItem.getName(),
                stockItem.getAvailable(),
                stockItem.getReserved());
    }
}
