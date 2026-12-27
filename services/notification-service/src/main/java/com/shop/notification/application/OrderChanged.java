package com.shop.notification.application;

/** Something happened to an order. LiveMessages tells it to the open order lists of the admins. */
public record OrderChanged(Long orderId) {
}
