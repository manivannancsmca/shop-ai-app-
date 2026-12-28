package com.shop.assistant.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WishQuestionTest {

    @ParameterizedTest
    @ValueSource(strings = {"I need eggs for a cake", "I want tomatoes for a salad", "I would like some orange juice",
            "I’d like a soft bread", "I am looking for nuts without salt", "Something to wash my hands",
            "Which rice is good for biryani?", "A cold drink under 100 rupees", "How many pieces are in one pack?",
            "How big is the pack of basmati rice?"})
    void aWish(String question) {
        assertTrue(WishQuestion.matches(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"The milk arrived spoiled. How fast do I have to tell you?", "I want to return the eggs",
            "I need my money for the bad milk", "I want to pay with cash", "I need the invoice for my rice",
            "I want to cancel", "I need a new address for my parcel", "Is there free delivery under 500 rupees?",
            "How many days do I have to return a product?", "The milk went bad because I did not keep it cold. Do you pay?"})
    void aQuestionAboutOurRules(String question) {
        assertFalse(WishQuestion.matches(question));
    }
}
