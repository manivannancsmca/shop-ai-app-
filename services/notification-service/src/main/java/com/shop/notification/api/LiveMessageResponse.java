package com.shop.notification.api;

/** "orderId" is null if the message is not about an order. */
public record LiveMessageResponse(String title, String text, Long orderId) {
}
