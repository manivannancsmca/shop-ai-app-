package com.shop.order.domain;

/**
 * PLACED -> STOCK_RESERVED, and both can go to CANCELLED.
 * CONFIRMED, SHIPPED, DELIVERED and the refund statuses come with the payment phase.
 */
public enum OrderStatus {
    PLACED,         // we received the order
    STOCK_RESERVED, // the items are set aside, waiting for payment
    CANCELLED       // no stock, not paid in time, or cancelled by the customer
}
