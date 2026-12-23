package com.shop.productcommand.api;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ChangePriceRequest(
        @NotNull Long version,
        @NotNull @Positive(message = "Enter a price above zero.") @Digits(integer = 15, fraction = 2) BigDecimal price) {
}
