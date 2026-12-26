package com.shop.assistant.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MatchQuestionTest {

    @Test
    void findsTheProduct() {
        assertEquals("the rice", find("What goes well with the rice?"));
        assertEquals("rice", find("What goes with rice?"));
        assertEquals("Basmati Rice", find("Which products go well together with Basmati Rice?"));
        assertEquals("it", find("What tastes good with it?"));
        assertEquals("fish", find("What can I eat with fish?"));
        assertEquals("the bread", find("What should I buy with the bread?"));
        assertEquals("rice", find("Does the fish go with rice?"));
    }

    @Test
    void otherQuestionsAreNotAboutThis() {
        assertNull(MatchQuestion.find("Can I pay with UPI?"));
        assertNull(MatchQuestion.find("Can I order with cash?"));
        assertNull(MatchQuestion.find("What is wrong with my order?"));
        assertNull(MatchQuestion.find("Do you have rice?"));
        assertNull(MatchQuestion.find("I want to talk with a person"));
        assertNull(MatchQuestion.find("What goes well with?"));
    }

    private String find(String question) {
        return MatchQuestion.find(question).productText();
    }
}
