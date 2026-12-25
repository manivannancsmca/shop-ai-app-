package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PriceQuestionTest {

    private static final Product MILK = new Product(2L, "Fresh Milk", "Fresh cow milk.",
            "Morning Farm", "Dairy & Eggs", new BigDecimal("190.00"), "INR", Map.of(), 10, 4.3, 12);

    @ParameterizedTest
    @ValueSource(strings = {"How much is the milk?", "How much is it?", "how much does the milk cost?",
            "What is the price of the milk?", "What's the price of milk", "Price of milk?", "What does the milk cost?"})
    void asksForAPrice(String question) {
        assertTrue(PriceQuestion.matches(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"How much is the delivery?", "How much does the milk weigh?", "How much is in one pack?",
            "How much is left?", "Is the milk good for coffee?", "How much did I pay for my order?",
            "How much is the milk, and is it good for coffee?"})
    void asksForSomethingElse(String question) {
        assertFalse(PriceQuestion.matches(question));
    }

    @Test
    void writesThePriceOfOurDatabase() {
        assertEquals("The Fresh Milk costs ₹190.", PriceQuestion.answer(List.of(MILK)));
    }

    @Test
    void withNoProductOrManyProductsTheModelMustHelp() {
        assertNull(PriceQuestion.answer(List.of()));
        assertNull(PriceQuestion.answer(List.of(MILK, MILK, MILK)));
    }
}
