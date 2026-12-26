package com.shop.order.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** The shop is in India, so a day starts at midnight in India. */
public final class ShopTime {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private ShopTime() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }

    public static LocalDate toDay(Instant time) {
        return LocalDate.ofInstant(time, ZONE);
    }

    public static Instant startOf(LocalDate day) {
        return day.atStartOfDay(ZONE).toInstant();
    }
}
