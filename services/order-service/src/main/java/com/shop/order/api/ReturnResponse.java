package com.shop.order.api;

import com.shop.order.domain.OrderReturn;

import java.math.BigDecimal;
import java.time.Instant;

public record ReturnResponse(
        Long id,
        String returnNumber,
        Long orderId,
        Long productId,
        String productName,
        int quantity,
        BigDecimal refundAmount,
        String currency,
        String reason,
        String status,
        String answer,
        String courier,
        String trackingNumber,
        int damagedQuantity,
        Instant requestedAt,
        Instant updatedAt,
        Long version) {

    public static ReturnResponse from(OrderReturn orderReturn) {
        return new ReturnResponse(
                orderReturn.getId(),
                orderReturn.getReturnNumber(),
                orderReturn.getOrderId(),
                orderReturn.getProductId(),
                orderReturn.getProductName(),
                orderReturn.getQuantity(),
                orderReturn.getRefundAmount(),
                orderReturn.getCurrency(),
                orderReturn.getReason(),
                orderReturn.getStatus().name(),
                orderReturn.getAnswer(),
                orderReturn.getCourier(),
                orderReturn.getTrackingNumber(),
                orderReturn.getDamagedQuantity(),
                orderReturn.getRequestedAt(),
                orderReturn.getUpdatedAt(),
                orderReturn.getVersion());
    }
}
