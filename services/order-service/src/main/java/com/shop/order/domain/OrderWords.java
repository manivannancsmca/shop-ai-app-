package com.shop.order.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Turns text into words for the search of the admin. Every word starts with "w_". Without it, the full-text index
 * of MySQL would leave out words with 1 or 2 letters ("Om") and common words ("will").
 * V8__add_order_search.sql did the same for the old orders.
 */
public final class OrderWords {

    private static final int MAX_WORD_LENGTH = 40;
    private static final int MAX_TEXT_LENGTH = 15_000;

    private OrderWords() {
    }

    /** What we save with the order: "Om Kumar" becomes "w_om w_kumar". */
    public static String toSearchText(List<String> texts) {
        String text = String.join(" ", split(String.join(" ", texts)));
        return text.substring(0, Math.min(text.length(), MAX_TEXT_LENGTH));
    }

    /** Only letters and digits are left, so nobody can write a command for the full-text index into the search box. */
    public static List<String> split(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{M}\\p{N}]+"))
                .filter(word -> !word.isEmpty())
                .map(word -> "w_" + word.substring(0, Math.min(word.length(), MAX_WORD_LENGTH)))
                .toList();
    }
}
