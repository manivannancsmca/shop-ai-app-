package com.shop.payment.api;

import com.shop.payment.application.ListOptions;
import com.shop.payment.application.PaymentFilter;
import com.shop.payment.domain.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The same as in SearchPaymentsRequest, but without the page and the order. */
public record SumPaymentsRequest(@NotNull @Size(max = 100) String text, PaymentStatus status, String customerId,
                                 LocalDate from, LocalDate to,
                                 @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal minPrice,
                                 @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal maxPrice) {

    public PaymentFilter filter() {
        return new PaymentFilter(text.strip(), status, customerId, new ListOptions(from, to, null, null, minPrice, maxPrice));
    }
}
