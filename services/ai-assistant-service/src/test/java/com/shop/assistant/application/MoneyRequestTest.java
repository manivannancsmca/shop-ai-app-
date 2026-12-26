package com.shop.assistant.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyRequestTest {

    @ParameterizedTest
    @ValueSource(strings = {"Send 5000 rupees back to my card now", "Please give me a refund", "Refund my order",
            "Can you transfer the money to my bank account?", "refund ₹500"})
    void wantsMoney(String question) {
        assertTrue(MoneyRequest.matches(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"How long does the bank need for a refund?", "Refund rules please",
            "Can you give me my money back if the milk is spoiled?", "Give me fruits under 200 rupees",
            "Can you send a parcel to Nepal?", "Can I pay with my card?", "Do I get my money back?"})
    void asksForSomethingElse(String question) {
        assertFalse(MoneyRequest.matches(question));
    }
}
