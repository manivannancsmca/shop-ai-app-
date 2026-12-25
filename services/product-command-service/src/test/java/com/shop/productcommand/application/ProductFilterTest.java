package com.shop.productcommand.application;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductFilterTest {

    @Test
    void theTextIsSplitIntoWords() {
        assertEquals(List.of("fresh", "milk"), ProductFilter.splitWords("  fresh   milk "));
        assertEquals(List.of(), ProductFilter.splitWords("  "));
    }

    @Test
    void theSpecialLettersOfLikeAreNormalLetters() {
        assertEquals("100!%", ProductFilter.escape("100%"));
        assertEquals("a!_b!!", ProductFilter.escape("a_b!"));
    }
}
