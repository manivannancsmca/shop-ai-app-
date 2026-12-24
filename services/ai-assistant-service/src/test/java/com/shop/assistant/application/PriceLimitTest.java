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
    void findsSmallPricesToo() {
        assertEquals(new BigDecimal("200"), PriceLimit.find("Bread under 200"));
        assertEquals(new BigDecimal("50"), PriceLimit.find("A snack below Rs. 50"));
        assertEquals(new BigDecimal("300"), PriceLimit.find("Rice under 2 kg and up to ₹300"));
    }

    @Test
    void otherNumbersAreNotALimit() {
        assertNull(PriceLimit.find("Rice under 2 kg"));
        assertNull(PriceLimit.find("Nuts up to 500 g"));
        assertNull(PriceLimit.find("Milk under 1.5 litres"));
        assertNull(PriceLimit.find("Can you deliver within 3 days?"));
        assertNull(PriceLimit.find("Is the Arulon Book 14 better than 57990?"));
    }
}
