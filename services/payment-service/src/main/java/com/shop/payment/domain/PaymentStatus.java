package com.shop.payment.domain;

public enum PaymentStatus {
    NEW,            // the stock is reserved, the customer can pay now
    STARTED,        // the customer has the link to the payment page
    UNKNOWN,        // the provider did not answer. We ask again later and never guess
    SUCCEEDED,      // the money is here
    FAILED,         // the provider said no
    CANCELLED,      // the order was cancelled before the customer paid
    REFUND_PENDING, // we must send the money back
    REFUNDED        // the money was sent back
}
