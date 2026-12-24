package com.shop.inventory.domain;

/** Why the stock changed. An admin chooses one of the first three on the stock screen. */
public enum AdjustmentReason {
    NEW_DELIVERY,
    COUNT_CORRECTION,
    DAMAGED,
    CUSTOMER_RETURN // set by our code when a returned product arrives
}
