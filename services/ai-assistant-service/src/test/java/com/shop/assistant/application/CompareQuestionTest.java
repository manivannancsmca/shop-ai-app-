package com.shop.assistant.application;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompareQuestionTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "Compare fresh milk and toned milk",
            "Can you please compare the Fresh Milk with your Toned Milk for me?",
            "compare fresh milk to toned milk for tea",
            "Compare the prices of fresh milk and toned milk.",
            "fresh milk vs toned milk",
            "Fresh milk v/s toned milk?",
            "What is the difference between fresh milk and toned milk?",
            "What's the difference between fresh milk and toned milk",
            "How is fresh milk different from toned milk?",
            "Which is cheaper, fresh milk or toned milk?",
            "Which one is better: fresh milk or toned milk?",
            "Is fresh milk cheaper than toned milk?",
            "How much is fresh milk compared to toned milk?",
            "Hi Kadai. Compare fresh milk and toned milk. I need it for coffee."})
    void findsBothProducts(String question) {
        CompareQuestion found = CompareQuestion.find(question);

        assertNotNull(found, question);
        assertEquals(List.of("fresh milk", "toned milk"), found.parts());
    }

    @Test
    void findsMoreThanTwoProducts() {
        assertEquals(List.of("toor dal", "moong dal", "urad dal"),
                CompareQuestion.find("Compare toor dal, moong dal and urad dal").parts());
    }

    /** One word for several products. The number says how many of them. */
    @ParameterizedTest
    @CsvSource({"Compare your teas,teas,4", "Compare two kinds of rice for me,rice,2",
            "Compare 3 types of biscuits,biscuits,3", "Compare all your dals under 150 rupees,dals,4",
            "What is the difference between your teas?,teas,4"})
    void findsAKindOfProduct(String question, String kind, int count) {
        CompareQuestion found = CompareQuestion.find(question);

        assertEquals(List.of(kind), found.parts());
        assertEquals(count, found.count());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Compare them", "Compare these two", "Can you compare both?", "What is the difference?",
            "Which one is cheaper?", "Which of these is the cheapest?", "And which is better?"})
    void withoutANameItMeansTheLastProducts(String question) {
        CompareQuestion found = CompareQuestion.find(question);

        assertNotNull(found, question);
        assertEquals(List.of(), found.parts());
    }

    @Test
    void itCanBeOneOfTheProducts() {
        assertEquals(List.of("it", "toned milk"), CompareQuestion.find("Compare it with toned milk").parts());
    }

    /** "milk or curd?" can mean something else, so we compare only if we really find two products. */
    @Test
    void knowsIfTheCustomerSaidIt() {
        assertTrue(CompareQuestion.find("Compare fresh milk and toned milk").isClear());
        assertFalse(CompareQuestion.find("Which is better, fresh milk or toned milk?").isClear());
    }

    @ParameterizedTest
    @ValueSource(strings = {"How much is the milk?", "Do you have tea or coffee?", "Which is the cheapest tea?",
            "What is best for biryani?", "Which tea is good for a cold?", "Can I pay by card or UPI?",
            "I want to buy rice and dal", "Which has the best reviews in snacks?", "Is the milk fresh?"})
    void otherQuestionsAreNotAComparison(String question) {
        assertNull(CompareQuestion.find(question), question);
    }
}
