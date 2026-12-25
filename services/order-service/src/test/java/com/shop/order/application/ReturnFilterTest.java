package com.shop.order.application;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReturnFilterTest {

    @Test
    void aNumberWithAPrefixIsOnlyOneThing() {
        assertEquals(12L, ReturnFilter.findNumber("r-12", "R-"));
        assertNull(ReturnFilter.findNumber("r-12", "KD-"));
        assertEquals(10001L, ReturnFilter.findNumber("KD-10001", "KD-"));
        assertNull(ReturnFilter.findNumber("KD-10001", "R-"));
    }

    @Test
    void aNumberWithoutAPrefixCanBeBoth() {
        assertEquals(12L, ReturnFilter.findNumber("12", "R-"));
        assertEquals(12L, ReturnFilter.findNumber("12", "KD-"));
    }

    @Test
    void otherWordsAreNoNumbers() {
        assertNull(ReturnFilter.findNumber("milk", "R-"));
        assertNull(ReturnFilter.findNumber("1234567890123456789", "R-"));
    }

    @Test
    void theTextIsSplitAndSpecialLettersAreNormalLetters() {
        assertEquals(List.of("broken", "milk"), ReturnFilter.splitWords("  broken   milk "));
        assertEquals(List.of(), ReturnFilter.splitWords(" "));
        assertEquals("100!%!_!!", ReturnFilter.escape("100%_!"));
    }
}
