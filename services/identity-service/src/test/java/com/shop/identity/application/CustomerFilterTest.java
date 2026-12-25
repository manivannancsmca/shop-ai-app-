package com.shop.identity.application;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CustomerFilterTest {

    @Test
    void theTextIsSplitIntoWords() {
        assertEquals(List.of("asha", "rao@example.com"), CustomerFilter.splitWords("  asha   rao@example.com "));
        assertEquals(List.of(), CustomerFilter.splitWords("  "));
    }

    @Test
    void theUnderscoreInAnEmailIsANormalLetter() {
        assertEquals("asha!_rao@example.com", CustomerFilter.escape("asha_rao@example.com"));
        assertEquals("!%!!", CustomerFilter.escape("%!"));
    }
}
