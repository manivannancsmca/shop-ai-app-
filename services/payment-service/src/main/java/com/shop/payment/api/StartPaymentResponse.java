package com.shop.payment.api;

/** The browser sends the customer to this address. */
public record StartPaymentResponse(String paymentUrl) {
}
