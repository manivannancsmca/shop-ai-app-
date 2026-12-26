package com.shop.order.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** version: of the delivery time that the admin has read. */
public record ChangeMaxOrdersRequest(@NotNull @Min(1) @Max(1000) Integer maxOrders, @NotNull Long version) {
}
