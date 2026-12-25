package com.shop.order.domain;

/** What must happen next, before an order can go on. */
public enum WaitingFor {
    STOCK,      // inventory-service must reserve the items
    PAYMENT,    // the customer must pay
    REFUND,     // payment-service must send the money back
    STOCK_BACK  // the order is cancelled, and inventory-service must put the items back
}
