package com.shop.order.application;

import com.shop.order.domain.BigCity;
import com.shop.order.domain.DeliverySlot;

import java.util.List;

/** What a customer can choose for one PIN code. city is null if it is not a big city, and then there are no slots. */
public record FreeSlots(BigCity city, List<Slot> slots) {

    public record Slot(DeliverySlot slot, boolean full) {
    }
}
