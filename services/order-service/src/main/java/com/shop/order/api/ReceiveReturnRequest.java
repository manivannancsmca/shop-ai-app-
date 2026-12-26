package com.shop.order.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** damagedQuantity: pieces that we cannot sell again. 0 if all of them are fine. */
public record ReceiveReturnRequest(
        @NotNull Long version,
        @NotNull(message = "Please write how many pieces are damaged, or 0.")
        @Min(value = 0, message = "The number cannot be negative.") Integer damagedQuantity) {
}
