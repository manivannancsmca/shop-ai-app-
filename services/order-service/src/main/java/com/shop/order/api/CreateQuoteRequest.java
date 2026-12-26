package com.shop.order.api;

import com.shop.order.application.ChosenDelivery;
import com.shop.order.application.RequestedItem;
import com.shop.order.domain.DeliveryAddress;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * address can be missing. Then we use the address of the customer's last order. delivery is missing for the
 * normal delivery with a courier. couponCode can be missing too.
 */
public record CreateQuoteRequest(
        @NotEmpty @Size(max = 10) List<@NotNull @Valid RequestedItem> items,
        @Valid DeliveryAddress address,
        @Valid ChosenDelivery delivery,
        @Size(max = 20) String couponCode) {
}
