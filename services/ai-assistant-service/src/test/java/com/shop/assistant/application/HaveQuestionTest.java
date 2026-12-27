package com.shop.assistant.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HaveQuestionTest {

    @ParameterizedTest
    @CsvSource({
            "Do you have rice?, rice",
            "do you have rice, rice",
            "Do you have rice ?, rice",
            "Do you sell any green tea?, green tea",
            "Do you have the Basmati Rice?, Basmati Rice",
            "Do you have some whole wheat bread?, whole wheat bread"})
    void findsTheWordsForTheProduct(String question, String product) {
        assertEquals(product, HaveQuestion.findProduct(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"What does rice cost?", "Do you have rice under 200 rupees?", "Do you have rice 5 kg?",
            "Do you have rice, and is it good for biryani?", "Which rice do you have?",
            "Do you have something that is good for my hair?"})
    void asksForSomethingElse(String question) {
        assertNull(HaveQuestion.findProduct(question));
    }
}
