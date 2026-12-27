package com.shop.payment.api;

import com.shop.payment.application.ListOptions;
import com.shop.payment.application.PaymentFilter;
import com.shop.payment.domain.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The text can be empty. Status and customerId can be null: then all payments are searched.
 * The last six are optional, see ListOptions. The days are the days when the payment page was opened.
 */
public record SearchPaymentsRequest(
        @NotNull @Size(max = 100) String text,
        PaymentStatus status,
        String customerId,
        @Min(0) int page,
        @Min(1) @Max(100) int size,
        LocalDate from,
        LocalDate to,
        String sort,
        Boolean desc,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal minPrice,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal maxPrice) {

    public PaymentFilter filter() {
        return new PaymentFilter(text.strip(), status, customerId, new ListOptions(from, to, sort, desc, minPrice, maxPrice));
    }
}
