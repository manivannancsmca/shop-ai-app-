package com.shop.order.application;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** What the customer wants to buy. There is no price here: the server decides the price. */
public record RequestedItem(
        @NotNull Long productId,
        @NotNull @Min(1) @Max(10) Integer quantity) {
}
