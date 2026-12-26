package com.shop.payment.api;

import com.shop.payment.domain.PaymentStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The text can be empty. Status and customerId can be null: then all payments are searched. */
public record SearchPaymentsRequest(
        @NotNull @Size(max = 100) String text,
        PaymentStatus status,
        String customerId,
        @Min(0) int page,
        @Min(1) @Max(100) int size) {
}
