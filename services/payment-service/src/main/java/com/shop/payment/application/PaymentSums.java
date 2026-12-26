package com.shop.payment.application;

import java.math.BigDecimal;

/** paid: all money that arrived. refunded: the part of it that is already back at the customers. */
public record PaymentSums(BigDecimal paid, BigDecimal refunded) {
}
