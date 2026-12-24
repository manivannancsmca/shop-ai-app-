package com.shop.payment.domain;

public enum RefundStatus {
    PENDING, // we must send the money back
    DONE     // the money was sent back
}
