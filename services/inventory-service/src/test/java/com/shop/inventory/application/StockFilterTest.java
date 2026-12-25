package com.shop.inventory.application;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StockFilterTest {

    @Test
    void theTextIsSplitIntoWords() {
        assertEquals(List.of("fresh", "milk"), StockFilter.splitWords("  fresh   milk "));
        assertEquals(List.of(), StockFilter.splitWords("  "));
    }

    @Test
    void theSpecialLettersOfLikeAreNormalLetters() {
        assertEquals("100!%", StockFilter.escape("100%"));
        assertEquals("a!_b!!", StockFilter.escape("a_b!"));
    }
}
