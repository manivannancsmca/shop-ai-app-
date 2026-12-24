package com.shop.order.domain;

/**
 * The normal way: REQUESTED -> ACCEPTED -> REFUND_PENDING -> REFUNDED
 * The shop can say no: REQUESTED or ACCEPTED -> REFUSED
 */
public enum ReturnStatus {
    REQUESTED,      // the customer asked, an admin must decide
    ACCEPTED,       // the customer can send the product
    REFUND_PENDING, // the product is back, the money is on its way
    REFUNDED,       // the customer has the money back
    REFUSED         // the shop said no. This is final
}
