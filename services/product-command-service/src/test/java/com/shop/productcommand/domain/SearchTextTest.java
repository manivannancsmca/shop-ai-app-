package com.shop.productcommand.domain;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SearchTextTest {

    @Test
    void capitalLettersAndAccentsDoNotMatter() {
        assertEquals("creme caramel\nkd-12", read(SearchText.of("Crème Caramel", "KD-12")));
        assertEquals(List.of("%creme%"), values(" CRÈME "));
    }

    @Test
    void hindiAndTamilKeepTheirSigns() {
        assertEquals("दूध பால்", read(SearchText.of("दूध பால்")));
    }

    @Test
    void theTextIsSplitAndSpecialLettersAreNormalLetters() {
        assertEquals(List.of("%fresh%", "%milk%"), values("  fresh   milk "));
        assertEquals(List.of(), values(" "));
        assertEquals(List.of("%100!%!!!_%"), values("100%!_"));
    }

    @Test
    void aVeryLongTextIsCut() {
        assertEquals(16_000, SearchText.of("a".repeat(20_000)).length);
    }

    private static List<String> values(String text) {
        return SearchText.toLikeValues(text).stream().map(SearchTextTest::read).toList();
    }

    private static String read(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
