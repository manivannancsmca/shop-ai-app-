package com.shop.payment.api;

import com.shop.payment.domain.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The same as in SearchPaymentsRequest, but without the page. */
public record SumPaymentsRequest(@NotNull @Size(max = 100) String text, PaymentStatus status, String customerId) {
}
