package com.shop.order.api;

import com.shop.order.domain.DeliverySlot;
import com.shop.order.domain.DeliveryWindow;

import java.time.DayOfWeek;
import java.util.List;

/** For the admin. time: "10 am to 1 pm". maxOrders: on each day. */
public record DeliveryWindowResponse(Long id, String city, String time, List<DayOfWeek> weekdays, int maxOrders,
                                     boolean active, Long version) {

    public static DeliveryWindowResponse from(DeliveryWindow window) {
        return new DeliveryWindowResponse(window.getId(), window.getCity().getTitle(),
                DeliverySlot.hours(window.getStartHour(), window.getEndHour()), window.getWeekdays(),
                window.getMaxOrders(), window.isActive(), window.getVersion());
    }
}
