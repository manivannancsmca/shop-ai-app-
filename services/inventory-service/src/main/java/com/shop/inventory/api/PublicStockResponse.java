package com.shop.inventory.api;

import com.shop.inventory.domain.StockItem;

/**
 * "available" is at most 10, because nobody can buy more than 10.
 * So other shops cannot see how many pieces we really have.
 */
public record PublicStockResponse(Long productId, int available) {

    public static PublicStockResponse from(StockItem stockItem) {
        return new PublicStockResponse(stockItem.getProductId(), Math.min(stockItem.getAvailable(), 10));
    }
}
