package com.shop.rag.application;

import com.shop.rag.domain.Section;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextSplitterTest {

    @Test
    void everyHeadingStartsASection() {
        List<Section> sections = TextSplitter.splitIntoSections("Hello\n\n## Cost\nFree.\n\n## Empty\n\n## Time\n2 days.\n");

        assertEquals(List.of(new Section("", "Hello"), new Section("Cost", "Free."), new Section("Time", "2 days.")),
                sections);
    }

    @Test
    void aShortTextStaysInOnePart() {
        assertEquals(List.of("Delivery is free."), TextSplitter.splitLongText("Delivery is free."));
    }

    @Test
    void aLongTextIsCutBetweenWordsAndThePartsOverlap() {
        String text = "word ".repeat(1000).strip(); // 4999 letters

        List<String> parts = TextSplitter.splitLongText(text);

        assertEquals(3, parts.size());
        assertTrue(parts.stream().allMatch(part -> part.length() <= 2000));
        assertTrue(parts.getFirst().endsWith("word"));
        assertTrue(parts.stream().mapToInt(String::length).sum() > text.length());
    }

    @Test
    void aTextWithoutSpacesDoesNotRunForever() {
        assertEquals(3, TextSplitter.splitLongText("x".repeat(5000)).size());
    }
}
