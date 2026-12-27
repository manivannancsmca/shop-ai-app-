package com.shop.assistant.application;

import com.shop.assistant.domain.Product;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Compares the words of a question with the name of a product. */
final class ProductWords {

    /** These words are in many questions and descriptions, and say nothing about the product. */
    private static final Set<String> SMALL_WORDS = Set.of("best", "does", "from", "good", "have", "need", "some",
            "something", "that", "this", "want", "what", "which", "with", "without", "your");

    private ProductWords() {
    }

    /** "Do you sell fish?" fits to "Whole Sea Fish", and "hands" fits to "Hand Soap". */
    static boolean hasWordOf(Product product, String question) {
        List<String> words = getWords(question);
        return getWords(product.name()).stream()
                .anyMatch(name -> words.stream().anyMatch(word -> isSame(name, word)));
    }

    /** "red rice" does not fit to "Basmati Rice", because we do not know if it is red. Short words count too. */
    static boolean hasAllWords(Product product, String words) {
        List<String> name = splitWords(product.name());
        return splitWords(words).stream()
                .allMatch(word -> name.stream().anyMatch(part -> isSame(part, word)));
    }

    /** "wash" is in "for the washing machine". */
    static boolean isDescribedBy(Product product, String question) {
        List<String> description = getWords(product.description());
        return getWords(question).stream()
                .filter(word -> !SMALL_WORDS.contains(word))
                .anyMatch(word -> description.stream().anyMatch(text -> text.startsWith(word)));
    }

    /** Long words may have one typing mistake: "choclate" is "chocolate". But "better" is not "butter". */
    private static boolean isSame(String name, String word) {
        if (name.equals(word)) {
            return true;
        }
        int longer = Math.max(name.length(), word.length());
        int shorter = Math.min(name.length(), word.length());
        if (longer < 7 || longer - shorter > 1) {
            return false;
        }
        int sameAtStart = 0;
        while (sameAtStart < shorter && name.charAt(sameAtStart) == word.charAt(sameAtStart)) {
            sameAtStart++;
        }
        int sameAtEnd = 0;
        while (sameAtEnd < shorter - sameAtStart
                && name.charAt(name.length() - 1 - sameAtEnd) == word.charAt(word.length() - 1 - sameAtEnd)) {
            sameAtEnd++;
        }
        return longer - sameAtStart - sameAtEnd <= 1; // only one letter is different
    }

    /** Without short words, and without the "s" at the end. */
    private static List<String> getWords(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z]+"))
                .filter(word -> word.length() > 3)
                .map(word -> word.replaceAll("s$", ""))
                .toList();
    }

    /** All words, also "tea" and "egg", without the "s" at the end. */
    private static List<String> splitWords(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z]+"))
                .map(word -> word.replaceAll("s$", ""))
                .toList();
    }
}
