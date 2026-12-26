package com.shop.productcommand.domain;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Prepares text for a fast search. MySQL needs much time to compare "Crème" with "creme" in every row.
 * So we save small letters without accents next to the text, and MySQL compares only bytes.
 */
public final class SearchText {

    private static final int MAX_BYTES = 16_000; // the size of the column search_text

    private SearchText() {
    }

    /** What we save. A line break is between the texts, so a word is never found across two texts. */
    public static byte[] of(String... texts) {
        byte[] bytes = simplify(String.join("\n", texts)).getBytes(StandardCharsets.UTF_8);
        return bytes.length > MAX_BYTES ? Arrays.copyOf(bytes, MAX_BYTES) : bytes;
    }

    /** One value for "like ? escape '!'" for every word. "%" and "_" in a word are normal letters. */
    public static List<byte[]> toLikeValues(String text) {
        if (text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(simplify(text.strip()).split("\\s+"))
                .map(word -> "%" + word.replaceAll("[!%_]", "!$0") + "%")
                .map(value -> value.getBytes(StandardCharsets.UTF_8))
                .toList();
    }

    /** "Crème" becomes "creme". Only accents of Latin letters go away: the signs of Hindi or Tamil stay. */
    private static String simplify(String text) {
        String withoutAccents = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}", "");
        return Normalizer.normalize(withoutAccents, Normalizer.Form.NFC);
    }
}
