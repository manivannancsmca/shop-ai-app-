package com.shop.assistant.application;

import com.shop.assistant.domain.Evidence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PermissionQuestionTest {

    @ParameterizedTest
    @ValueSource(strings = {"Can I return it?", "I opened the pack. can I send it back?", "May I cancel?",
            "Is it possible to pay with UPI?", "The date on the pack is over. What can I do?"})
    void asksIfItIsAllowed(String question) {
        assertTrue(PermissionQuestion.matches(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"How can I pay?", "Where can I find the invoice?", "What can I buy?", "What does delivery cost?"})
    void asksForSomethingElse(String question) {
        assertFalse(PermissionQuestion.matches(question));
    }

    @Test
    void aVeryLongRuleIsNotShown() {
        assertEquals("Yes, within 10 days.", PermissionQuestion.answer("Yes, within 10 days.", rule("x".repeat(500))));
        assertEquals("Only if it is closed.", PermissionQuestion.answer("Yes.", rule("Only if it is closed.")));
    }

    private Evidence rule(String text) {
        return new Evidence(1L, 1, "Returns", "Opened products", text);
    }
}
