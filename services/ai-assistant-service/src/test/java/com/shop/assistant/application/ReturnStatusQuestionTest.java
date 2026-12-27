package com.shop.assistant.application;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReturnStatusQuestionTest {

    @ParameterizedTest
    @ValueSource(strings = {"Where is my return?", "What is the status of my return?", "Did my return arrive?",
            "Where is my return parcel?", "Has my last return been accepted?", "Did you get my returned rice?",
            "When do I get the money for my return?", "Where is my retrun?", "Show my returns", "r-12", "What about R-12?",
            "Where is the refund for my return?"})
    void isAboutAReturnOfTheCustomer(String question) {
        assertNotNull(ReturnStatusQuestion.find(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Can I return my order?", "How do I return a product?", "How long does my return take?",
            "Do I have to pay for my return?", "Where do I send my return?", "Can I cancel my return?",
            "What happens if my return is late?", "Who pays for my return?", "When does my return period end?",
            "How many days do I have to return a product?", "Where is my order?", "Where does the refund go after a return?",
            "Where do I find my return label?", "Do you have the R-Kelly rice?"})
    void isNotAboutAReturnOfTheCustomer(String question) {
        assertNull(ReturnStatusQuestion.find(question));
    }

    @Test
    void findsTheNumbers() {
        ReturnStatusQuestion question = ReturnStatusQuestion.find("Where is my return r-12 of the order kd-10001?");

        assertEquals("R-12", question.returnNumber());
        assertEquals("KD-10001", question.orderNumber());
        assertFalse(question.asksForAll());
        assertTrue(ReturnStatusQuestion.find("Show all my returns").asksForAll());
    }
}
