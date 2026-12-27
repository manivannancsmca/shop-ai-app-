package com.shop.order.domain;

/**
 * The normal way:    PLACED -> STOCK_RESERVED -> CONFIRMED -> PACKED -> SHIPPED -> DELIVERED
 * The admin can leave out PACKED and ship at once.
 * Not paid:          PLACED or STOCK_RESERVED -> CANCELLED
 * Paid, then cancel: CONFIRMED or PACKED -> REFUND_PENDING -> REFUNDED
 */
public enum OrderStatus {
    PLACED,         // we received the order
    STOCK_RESERVED, // the items are set aside, waiting for payment
    CONFIRMED,      // paid, we are packing it
    PACKED,         // the parcel is ready and waits for the courier
    SHIPPED,        // on the way to the customer. It can no longer be cancelled
    DELIVERED,      // the customer has it
    CANCELLED,      // no stock, not paid, or cancelled by the customer before paying
    REFUND_PENDING, // cancelled after paying, the money is on its way back
    REFUNDED        // the customer has the money back
}
