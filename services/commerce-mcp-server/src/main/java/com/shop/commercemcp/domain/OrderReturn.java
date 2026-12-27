package com.shop.commercemcp.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;

/**
 * A product that the customer sends back, as an AI application sees it.
 * The reason of the customer is not in it: it is free text, and nobody needs it to answer "Where is my return?".
 * answer is there only if our team refused the return. courier and trackingNumber are there after the customer sent the parcel.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderReturn(
        String returnNumber,
        String orderNumber,
        String productName,
        int quantity,
        String status,
        BigDecimal refundAmount,
        String currency,
        @Nullable String answer,
        @Nullable String courier,
        @Nullable String trackingNumber) {
}
