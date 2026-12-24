package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class BuyQuestionTest {

    @ParameterizedTest
    @ValueSource(strings = {"I want to buy it", "Order two of these", "Please order the Drift mouse", "I'll take it",
            "I would like to order the Arulon Book 14", "Prepare an order for the Drift mouse"})
    void isAClearWish(String question) {
        assertNotNull(BuyQuestion.find(question, List.of()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"How can I order it?", "I do not want to buy it", "I don't want it", "Did I order this?",
            "Can I buy this with UPI?", "Where is my order?", "Cancel my order", "Which laptop should I buy?",
            "Is it light?", "Drift mouse"})
    void isNoClearWish(String question) {
        assertNull(BuyQuestion.find(question, List.of()));
    }

    @ParameterizedTest
    @CsvSource({"I want to buy the Arulon Book 14, 1", "Buy 2 Arulon Book 14, 2", "Order three of these, 3",
            "I want to buy the Arulon Book 14 and I need 4 pieces, 4", "Buy 50 of them, 50", "Buy 100000 of them, 999"})
    void readsTheQuantityButNotTheNumberInTheName(String question, int quantity) {
        assertEquals(quantity, BuyQuestion.find(question, List.of()).getQuantity("Arulon Book 14"));
    }

    @Test
    void aNameAfterWhichOneKeepsTheQuantity() {
        List<ChatMessage> chat = List.of(new ChatMessage(true, "Order two of these"),
                new ChatMessage(false, BuyQuestion.WHICH_ONE));

        assertEquals(2, BuyQuestion.find("The Arulon Book 14", chat).getQuantity("Arulon Book 14"));
    }
}
