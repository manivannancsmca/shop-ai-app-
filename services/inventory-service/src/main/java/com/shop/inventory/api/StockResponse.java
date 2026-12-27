package com.shop.inventory.api;

import com.shop.inventory.domain.StockItem;

/** sold is false if the admin retired the product. */
public record StockResponse(Long productId, String sku, String name, int available, int reserved,
                            boolean sold) {

    public static StockResponse from(StockItem stockItem) {
        return new StockResponse(
                stockItem.getProductId(),
                stockItem.getSku(),
                stockItem.getName(),
                stockItem.getAvailable(),
                stockItem.getReserved(),
                stockItem.isSold());
    }
}
