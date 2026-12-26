package com.shop.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The day and the hours that a customer chose. A copy, so an order stays the same when an admin changes the times. */
@Embeddable
public record DeliverySlot(
        @Column(name = "delivery_window_id") Long windowId,
        @Column(name = "delivery_day") LocalDate day,
        @Column(name = "delivery_start_hour") Integer startHour,
        @Column(name = "delivery_end_hour") Integer endHour) {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH);

    /** "Tuesday, 29 December, 10 am to 1 pm". The website, the emails and Ask Kadai all show this text. */
    public String toText() {
        return DAY.format(day) + ", " + hours(startHour, endHour);
    }

    /** "10 am to 1 pm" */
    public static String hours(int startHour, int endHour) {
        return hour(startHour) + " to " + hour(endHour);
    }

    private static String hour(int hour) {
        int onTheClock = hour % 12 == 0 ? 12 : hour % 12;
        return onTheClock + (hour < 12 ? " am" : " pm");
    }
}
