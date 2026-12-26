package com.shop.order.domain;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryWindowTest {

    @Test
    void theStartOfThePinCodeSaysTheCity() {
        assertEquals(Optional.of(BigCity.CHENNAI), BigCity.find("600042"));
        assertEquals(Optional.of(BigCity.DELHI), BigCity.find("110001"));
        assertEquals(Optional.empty(), BigCity.find("625001")); // Madurai
    }

    @Test
    void theTextIsEasyToRead() {
        assertEquals("Tuesday, 29 December, 10 am to 1 pm",
                new DeliverySlot(1L, LocalDate.of(2026, 12, 29), 10, 13).toText());
        assertEquals("12 pm to 3 pm", DeliverySlot.hours(12, 15));
    }

    @Test
    void itIsOnlyOnItsWeekdays() {
        DeliveryWindow window = window(10, 13, DayOfWeek.FRIDAY, DayOfWeek.MONDAY);

        assertEquals(List.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), window.getWeekdays());
        assertTrue(window.isOn(LocalDate.of(2026, 12, 28)));  // a Monday
        assertFalse(window.isOn(LocalDate.of(2026, 12, 29)));
    }

    @Test
    void thereIsNoDeliveryOnSundays() {
        assertEquals("NO_DELIVERY_ON_SUNDAYS", assertThrows(BusinessRuleException.class,
                () -> window(10, 13, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)).getCode());
    }

    @Test
    void theEndMustBeAfterTheStart() {
        assertEquals("DELIVERY_HOURS_WRONG", assertThrows(BusinessRuleException.class,
                () -> window(13, 13, DayOfWeek.MONDAY)).getCode());
    }

    @Test
    void theSameHoursCanHaveAnotherLimitOnOtherWeekdays() {
        DeliveryWindow window = window(10, 13, DayOfWeek.MONDAY, DayOfWeek.TUESDAY);

        assertTrue(window.isSameTimeAs(window(10, 13, DayOfWeek.TUESDAY)));
        assertFalse(window.isSameTimeAs(window(10, 13, DayOfWeek.SATURDAY)));
        assertFalse(window.isSameTimeAs(window(14, 17, DayOfWeek.MONDAY)));
    }

    private static DeliveryWindow window(int startHour, int endHour, DayOfWeek... weekdays) {
        return new DeliveryWindow(BigCity.CHENNAI, startHour, endHour, List.of(weekdays), 5);
    }
}
