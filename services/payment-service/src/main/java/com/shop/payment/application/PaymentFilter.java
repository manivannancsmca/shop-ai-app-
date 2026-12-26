package com.shop.payment.application;

import com.shop.payment.domain.PaymentStatus;

/** What the admin chose on the page. The text can be empty, and the others can be null: then they are not used. */
public record PaymentFilter(String text, PaymentStatus status, String customerId, ListOptions options) {
}
