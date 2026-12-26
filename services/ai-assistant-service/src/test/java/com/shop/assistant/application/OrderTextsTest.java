package com.shop.assistant.application;

import com.shop.assistant.domain.Order;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderTextsTest {

    private static final String TIME = "Tuesday, 29 December, 10 am to 1 pm";
    private static final String NOT_FIXED = "The exact day of delivery is not fixed yet.";

    @Test
    void anOpenOrderTellsTheChosenDeliveryTime() {
        Order order = order("CONFIRMED", TIME);

        assertTrue(OrderTexts.write(order).endsWith("The chosen delivery time is " + TIME + "."));
        assertFalse(OrderTexts.write(order).contains(NOT_FIXED));
        assertTrue(OrderTexts.writeStatus(order).endsWith("The chosen delivery time is " + TIME + "."));
    }

    @Test
    void theNormalDeliveryHasNoFixedDay() {
        assertTrue(OrderTexts.write(order("CONFIRMED", null)).endsWith(NOT_FIXED));
    }

    @Test
    void aCancelledOrderIsNotDelivered() {
        Order order = order("CANCELLED", TIME);

        assertFalse(OrderTexts.write(order).contains(TIME));
        assertFalse(OrderTexts.writeStatus(order).contains(TIME));
    }

    private static Order order(String status, String deliveryTime) {
        Instant time = Instant.parse("2026-12-27T10:00:00Z");
        return new Order(1L, "KD-1", status, "We pack it now.", time, time, List.of(new Order.Item("Fresh Milk", 1)),
                new BigDecimal("190"), "INR", null, null, deliveryTime);
    }
}
