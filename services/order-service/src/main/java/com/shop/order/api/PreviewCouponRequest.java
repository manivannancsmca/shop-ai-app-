package com.shop.order.api;

import com.shop.order.application.RequestedItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** The products in the cart. */
public record PreviewCouponRequest(@NotEmpty @Size(max = 100) List<@NotNull @Valid RequestedItem> items) {
}
