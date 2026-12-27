package com.shop.assistant.domain;

import java.math.BigDecimal;

/**
 * A product that the customer sends back. answer is null, except if our team refused the return.
 * courier and trackingNumber are null until the customer told us that the parcel is on its way.
 */
public record OrderReturn(
        String returnNumber,
        String orderNumber,
        String productName,
        int quantity,
        String status,
        BigDecimal refundAmount,
        String currency,
        String answer,
        String courier,
        String trackingNumber) {

    /** The customer or our team still has to do something. */
    public boolean isOpen() {
        return !status.equals("REFUNDED") && !status.equals("REFUSED");
    }
}
