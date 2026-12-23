package com.shop.cart.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SetQuantityRequest(@NotNull @Min(1) @Max(10) Integer quantity) {
}
