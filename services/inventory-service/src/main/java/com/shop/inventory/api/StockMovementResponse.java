package com.shop.inventory.api;

import com.shop.inventory.domain.StockMovement;

import java.time.Instant;

public record StockMovementResponse(Long productId, String name, int change, String reason, Instant createdAt) {

    public static StockMovementResponse from(StockMovement movement) {
        return new StockMovementResponse(
                movement.getStockItem().getProductId(),
                movement.getStockItem().getName(),
                movement.getQuantityChange(),
                movement.getReason().name(),
                movement.getCreatedAt());
    }
}
