package com.shop.governance.application;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SafetyFilterTest {

    @Test
    void theTextIsSplitAndSpecialLettersAreNormalLetters() {
        assertEquals(List.of("fresh", "milk"), SafetyFilter.splitWords("  fresh   milk "));
        assertEquals(List.of(), SafetyFilter.splitWords(" "));
        assertEquals("find!_products", SafetyFilter.escape("find_products"));
        assertEquals("100!%!!", SafetyFilter.escape("100%!"));
    }
}
