package com.shop.order.api;

import com.shop.order.domain.BigCity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.util.List;

/** Full hours only: startHour 10 and endHour 13 mean 10 am to 1 pm. maxOrders: on each day. */
public record CreateDeliveryWindowRequest(
        @NotNull BigCity city,
        @NotNull @Min(6) @Max(21) Integer startHour,
        @NotNull @Min(7) @Max(22) Integer endHour,
        @NotEmpty(message = "Choose at least one weekday.") List<@NotNull DayOfWeek> weekdays,
        @NotNull @Min(1) @Max(1000) Integer maxOrders) {
}
