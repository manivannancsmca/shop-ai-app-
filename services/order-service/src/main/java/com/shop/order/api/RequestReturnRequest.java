package com.shop.order.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequestReturnRequest(
        @NotNull Long productId,
        @NotNull @Min(1) Integer quantity,
        @NotBlank(message = "Please write the reason.") @Size(max = 500) String reason) {
}
