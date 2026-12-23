package com.shop.order.api;

import com.shop.order.application.RequestedItem;
import com.shop.order.domain.DeliveryAddress;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateQuoteRequest(
        @NotEmpty @Size(max = 10) List<@NotNull @Valid RequestedItem> items,
        @NotNull @Valid DeliveryAddress address) {
}
