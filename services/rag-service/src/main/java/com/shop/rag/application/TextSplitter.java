package com.shop.rag.application;

import com.shop.rag.domain.Section;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts a document into sections, and long sections into smaller parts.
 * Small parts are better: the search finds the exact place, and the AI model has less to read.
 */
public class TextSplitter {

    // Models count tokens. One token is about 4 letters, so this is about 500 tokens
    private static final int MAX_LENGTH = 2000;

    // The end of a part is also the start of the next one. So a sentence at the border is complete in one of them
    private static final int OVERLAP = 240;

    private TextSplitter() {
    }

    /** A new section starts at every line with "#" at the beginning, for example "## Opened products". */
    public static List<Section> splitIntoSections(String text) {
        List<Section> sections = new ArrayList<>();
        String title = "";
        StringBuilder sectionText = new StringBuilder();
        for (String line : text.lines().toList()) {
            if (line.startsWith("#")) {
                addSection(sections, title, sectionText);
                title = line.replaceFirst("#+", "").strip();
                sectionText = new StringBuilder();
            } else {
                sectionText.append(line).append("\n");
            }
        }
        addSection(sections, title, sectionText);
        return sections;
    }

    private static void addSection(List<Section> sections, String title, StringBuilder text) {
        if (!text.toString().isBlank()) {
            sections.add(new Section(title, text.toString().strip()));
        }
    }

    public static List<String> splitLongText(String text) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        while (text.length() - start > MAX_LENGTH) {
            // Cut at a space, not in the middle of a word
            int end = text.lastIndexOf(' ', start + MAX_LENGTH);
            if (end <= start + OVERLAP) {
                end = start + MAX_LENGTH; // there is no good space
            }
            parts.add(text.substring(start, end).strip());
            start = end - OVERLAP;
        }
        parts.add(text.substring(start).strip());
        return parts;
    }
}
