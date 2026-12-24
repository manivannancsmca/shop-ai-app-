package com.shop.assistant.application;

import org.junit.jupiter.api.Test;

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
}
