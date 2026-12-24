package com.shop.assistant.application;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PriceLimitTest {

    @Test
    void findsTheLimit() {
        assertEquals(new BigDecimal("60000"), PriceLimit.find("Light laptop under 60,000 for college"));
        assertEquals(new BigDecimal("60000"), PriceLimit.find("Laptop below ₹60000"));
        assertEquals(new BigDecimal("60000"), PriceLimit.find("Laptop under 2 kg and up to Rs. 60k"));
    }

    @Test
    void otherNumbersAreNotALimit() {
        assertNull(PriceLimit.find("Laptop under 2 kg with 16 GB"));
        assertNull(PriceLimit.find("Is the Arulon Book 14 better than 57990?"));
    }
}
