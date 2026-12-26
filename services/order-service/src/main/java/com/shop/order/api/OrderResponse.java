package com.shop.order.api;

import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.StatusChange;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** deliveryTime: "Tuesday, 29 December, 10 am to 1 pm", or null for the normal delivery with a courier. */
public record OrderResponse(
        Long id,
        String orderNumber,
        String customerId,
        String status,
        List<OrderItem> items,
        DeliveryAddress address,
        String deliveryTime,
        String couponCode,
        BigDecimal discount,
        BigDecimal total,
        String currency,
        Instant placedAt,
        String courier,
        String trackingNumber,
        List<StatusChange> progress) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomerId(),
                order.getStatus().name(),
                order.getItems(),
                order.getAddress(),
                order.getDeliveryTime(),
                order.getCouponCode(),
                order.getDiscount(),
                order.getTotal(),
                order.getCurrency(),
                order.getPlacedAt(),
                order.getCourier(),
                order.getTrackingNumber(),
                order.getHistory());
    }
}
