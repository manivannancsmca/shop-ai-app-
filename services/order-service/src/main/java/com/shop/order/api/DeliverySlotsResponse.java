package com.shop.order.api;

import com.shop.order.application.FreeSlots;
import com.shop.order.domain.DeliverySlot;

import java.time.LocalDate;
import java.util.List;

/** city is null if this is not a big city. Then there is only the normal delivery. */
public record DeliverySlotsResponse(String city, List<Slot> slots) {

    /** time: "10 am to 1 pm" */
    public record Slot(Long windowId, LocalDate day, String time, boolean full) {
    }

    public static DeliverySlotsResponse from(FreeSlots found) {
        String city = found.city() == null ? null : found.city().getTitle();
        List<Slot> slots = found.slots().stream().map(free -> {
            DeliverySlot slot = free.slot();
            return new Slot(slot.windowId(), slot.day(), DeliverySlot.hours(slot.startHour(), slot.endHour()), free.full());
        }).toList();
        return new DeliverySlotsResponse(city, slots);
    }
}
