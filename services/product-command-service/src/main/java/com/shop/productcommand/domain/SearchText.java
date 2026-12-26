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
    private static final int MAX_WORD_BYTES = 3000; // the size of the column word

    private SearchText() {
    }

    /** What we save. A line break is between the texts, so a word is never found across two texts. */
    public static byte[] of(String... texts) {
        return cut(simplify(String.join("\n", texts)).getBytes(StandardCharsets.UTF_8), MAX_BYTES);
    }

    /** The words that somebody searches, prepared in the same way as the saved texts. */
    public static List<String> toSearchWords(String text) {
        return text.isBlank() ? List.of()
                : Arrays.stream(simplify(text.strip()).split("\\s+")).distinct().toList();
    }

    /** The value for "like ? escape '!'". "%" and "_" in a word are normal letters. */
    public static byte[] toLikeValue(String searchWord) {
        return ("%" + searchWord.replaceAll("[!%_]", "!$0") + "%").getBytes(StandardCharsets.UTF_8);
    }

    /** Every word of a saved text, only once. For the word index. */
    public static List<byte[]> toWords(byte[] searchText) {
        return Arrays.stream(new String(searchText, StandardCharsets.UTF_8).split("\\s+"))
                .filter(word -> !word.isEmpty())
                .sorted() // two events at the same time save their words in the same order, so they never block each other
                .distinct()
                .map(word -> cut(word.getBytes(StandardCharsets.UTF_8), MAX_WORD_BYTES))
                .toList();
    }

    private static byte[] cut(byte[] bytes, int max) {
        return bytes.length > max ? Arrays.copyOf(bytes, max) : bytes;
    }

    /** "Crème" becomes "creme". Only accents of Latin letters go away: the signs of Hindi or Tamil stay. */
    private static String simplify(String text) {
        String withoutAccents = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}", "");
        return Normalizer.normalize(withoutAccents, Normalizer.Form.NFC);
    }
}
