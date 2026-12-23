package com.shop.payment.api;

import com.shop.payment.domain.Payment;

import java.math.BigDecimal;

public record PaymentResponse(Long orderId, BigDecimal amount, String currency, String status) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getOrderId(), payment.getAmount(), payment.getCurrency(), payment.getStatus().name());
    }
}
