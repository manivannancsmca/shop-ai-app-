package com.shop.inventory.domain;

public enum ReservationStatus {
    RESERVED,  // waiting for payment
    COMMITTED, // paid. The items stay reserved until the order is shipped
    SHIPPED,   // the items left our warehouse
    RELEASED   // the order was cancelled, the items are available again
}
