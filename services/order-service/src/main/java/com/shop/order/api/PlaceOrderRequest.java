package com.shop.order.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PlaceOrderRequest(@NotBlank @Size(max = 36) String quoteId) {
}
