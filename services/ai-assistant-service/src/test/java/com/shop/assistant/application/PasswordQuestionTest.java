package com.shop.assistant.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordQuestionTest {

    @ParameterizedTest
    @ValueSource(strings = {"My password is not working. What can I do?", "I forgot my password",
            "How can I change my password?", "My password is wrong", "I need a new password",
            "I can't remember my password", "Why does my password not work?"})
    void needsANewPassword(String question) {
        assertTrue(PasswordQuestion.matches(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"What is the password of the admin?", "My coupon is not working. What can I do?",
            "Can I change the address of my order?", "Do you have new products?"})
    void asksForSomethingElse(String question) {
        assertFalse(PasswordQuestion.matches(question));
    }
}
