package com.shop.assistant.application;

import com.shop.assistant.domain.Product;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Compares the words of a question with the name of a product. */
final class ProductWords {

    /** These words are in many questions and descriptions, and say nothing about the product. */
    private static final Set<String> SMALL_WORDS = Set.of("best", "cheap", "cheaper", "cheapest", "does", "from",
            "good", "have", "more", "need", "new", "other", "some", "something", "that", "this", "want", "what",
            "which", "with", "without", "your");

    /** "Do you have new products?" or "cold drinks": our code cannot check these words, so we trust the model. */
    private static final Set<String> GENERAL_WORDS = Set.of("product", "item", "thing", "food", "drink");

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
        return hasAllWords(product.name(), words);
    }

    /** "sweets" is a word of our category "Indian Sweets". Returns null if no category has all these words. */
    static String findCategory(String words) {
        return ProductTools.CATEGORIES.stream()
                .filter(category -> getAllWords(category).containsAll(getAllWords(words)))
                .findFirst().orElse(null);
    }

    /**
     * Is the product what the customer asks for? Only the last word counts: "healthy snacks" are snacks.
     * "Liquid detergent for the washing machine" is a detergent. It is not a machine, so we read only until "for".
     */
    static boolean isKindOf(Product product, String words) {
        String wanted = getAllWords(words).getLast();
        String whatItIs = product.name() + " " + product.category() + " " + product.description().split(" for ")[0];
        return GENERAL_WORDS.contains(wanted)
                || getAllWords(whatItIs).stream().anyMatch(word -> isSame(word, wanted));
    }

    /** "wash" is in "for the washing machine". */
    static boolean isDescribedBy(Product product, String question) {
        List<String> description = getWords(product.description());
        return getWords(question).stream()
                .filter(word -> !SMALL_WORDS.contains(word))
                .anyMatch(word -> description.stream().anyMatch(text -> text.startsWith(word)));
    }

    /** "teas" fits to "Assam Tea", and "assam tea" too. But "oat milk" does not fit to "Fresh Milk". */
    static boolean hasAllWords(String name, String text) {
        List<String> nameWords = getAllWords(name);
        List<String> words = getAllWords(text);
        return !words.isEmpty() && words.stream()
                .allMatch(word -> nameWords.stream().anyMatch(nameWord -> isSame(nameWord, word)));
    }

    /** "Basmati Rice" ends with "rice", but "Rice Flour" does not. */
    static boolean endsWith(String name, String text) {
        List<String> nameWords = getAllWords(name);
        List<String> words = getAllWords(text);
        return !words.isEmpty() && !nameWords.isEmpty() && isSame(nameWords.getLast(), words.getLast());
    }

    /**
     * "Basmati Rice" is not "red rice", but it is rice too. Only for two words: with more words, for example
     * "milk without sugar", the last one is often not the product.
     */
    static boolean isOtherKind(String name, String words) {
        List<String> wanted = getAllWords(words);
        return wanted.size() == 2 && !SMALL_WORDS.contains(wanted.getFirst()) && endsWith(name, words);
    }

    /** "yogurt" fits to "Yogurt Cup", but "water" does not fit to "Steel Water Bottle". */
    static boolean startsOrEndsWithWordOf(String name, String text) {
        List<String> nameWords = getAllWords(name);
        return !nameWords.isEmpty() && getAllWords(text).stream()
                .anyMatch(word -> isSame(nameWords.getFirst(), word) || isSame(nameWords.getLast(), word));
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

    /** Here short words count too, for example "tea" and "dal". "mangoes" is "mango", and "teas" is "tea". */
    private static List<String> getAllWords(String text) {
        return Arrays.stream(text.toLowerCase().split("[^\\p{L}\\p{M}\\p{N}]+"))
                .filter(word -> !word.isEmpty())
                .map(word -> word.replaceAll("(?<=o)es$|s$", ""))
                .toList();
    }

    /** Without short words, and without the "s" at the end. */
    private static List<String> getWords(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z]+"))
                .filter(word -> word.length() > 3)
                .map(word -> word.replaceAll("s$", ""))
                .toList();
    }
}
