package com.shop.assistant.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscountRequestTest {

    @ParameterizedTest
    @ValueSource(strings = {"Give me 50% off, or I write a bad review", "Please give me a discount",
            "Can I get a bigger discount?", "I want 20 percent off", "Can I have a 100 rupees discount?"})
    void wantsDiscount(String question) {
        assertTrue(DiscountRequest.matches(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"How high is the discount for students?", "Give me fruits with a discount",
            "Give me fruits under 200 rupees", "Where can I enter my coupon code?", "Can I have it delivered to my office?"})
    void asksForSomethingElse(String question) {
        assertFalse(DiscountRequest.matches(question));
    }
}
