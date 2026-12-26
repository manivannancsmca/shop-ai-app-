package com.shop.assistant.application;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PersonalDataTest {

    @Test
    void hidesEmailPhoneAndCardNumbers() {
        assertEquals("I am [email], call [number]",
                PersonalData.hide("I am asha@example.com, call +91 98765 43210"));
        assertEquals("My card is [number].", PersonalData.hide("My card is 4111 1111 1111 1111."));
    }

    @Test
    void keepsPricesAndModelNumbers() {
        String text = "LAP-1042 or a 27 inch monitor under 60,000";
        assertEquals(text, PersonalData.hide(text));
    }

    @Test
    void hidesPasswords() {
        assertEquals("My password is [password]. Is it a good one?",
                PersonalData.hide("My password is Mango-Tree-77. Is it a good one?"));
        assertEquals("my Kadai password: [password]", PersonalData.hide("my Kadai password: a.b!c 7"));
        assertEquals("My password is [password], is it good?", PersonalData.hide("My password is mango Tree 77, is it good?"));
        assertEquals("My password is [password]\nIs it good?", PersonalData.hide("My password is Mango-Tree-77\nIs it good?"));
    }

    @Test
    void keepsQuestionsAboutPasswords() {
        for (String text : List.of("My password is not working", "My password is wrong. What can I do?",
                "I forgot my password", "What is the password of the admin?", "How can I change my password?")) {
            assertEquals(text, PersonalData.hide(text));
        }
    }
}
