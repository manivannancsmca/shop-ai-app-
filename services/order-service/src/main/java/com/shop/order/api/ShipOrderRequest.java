package com.shop.order.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ShipOrderRequest(
        @NotBlank @Size(max = 50) String courier,
        @NotBlank @Size(max = 50) String trackingNumber) {
}
