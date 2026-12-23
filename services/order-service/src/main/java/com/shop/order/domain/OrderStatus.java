package com.shop.order.domain;

/**
 * The normal way:    PLACED -> STOCK_RESERVED -> CONFIRMED
 * Not paid:          PLACED or STOCK_RESERVED -> CANCELLED
 * Paid, then cancel: CONFIRMED -> REFUND_PENDING -> REFUNDED
 * SHIPPED and DELIVERED come in a later phase.
 */
public enum OrderStatus {
    PLACED,         // we received the order
    STOCK_RESERVED, // the items are set aside, waiting for payment
    CONFIRMED,      // paid
    CANCELLED,      // no stock, not paid, or cancelled by the customer before paying
    REFUND_PENDING, // cancelled after paying, the money is on its way back
    REFUNDED        // the customer has the money back
}
