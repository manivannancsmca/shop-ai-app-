package com.shop.order.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Send percent or amount, not both. At most 90 percent, so there is always something to pay.
 * Without customerId the coupon is for all customers. Without category it is for all products. Without firstDay it is valid at once.
 */
public record CreateCouponRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9]{4,20}", message = "Use 4 to 20 letters and numbers.") String code,
        @Size(max = 50) String customerId,
        @Size(max = 100) String category,
        @Min(1) @Max(90) Integer percent,
        @DecimalMin("1") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal amount,
        @NotNull @DecimalMin("0") @DecimalMax("10000000") @Digits(integer = 8, fraction = 2) BigDecimal minimumTotal,
        @NotNull @Min(1) @Max(1_000_000) Integer maxUses,
        LocalDate firstDay,
        @NotNull @FutureOrPresent LocalDate lastDay) {
}
