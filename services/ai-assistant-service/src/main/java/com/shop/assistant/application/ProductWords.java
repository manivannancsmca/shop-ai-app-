package com.shop.assistant.application;

import com.shop.assistant.domain.Product;

import java.util.Arrays;
import java.util.List;

/** Compares the words of a question with the name of a product. */
final class ProductWords {

    private ProductWords() {
    }

    /** "Do you sell fish?" fits to "Whole Sea Fish", and "hands" fits to "Hand Soap". */
    static boolean hasWordOf(Product product, String question) {
        List<String> words = getWords(question);
        return getWords(product.name()).stream().anyMatch(words::contains);
    }

    /** Without short words, and without the "s" at the end. */
    private static List<String> getWords(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z]+"))
                .filter(word -> word.length() > 3)
                .map(word -> word.replaceAll("s$", ""))
                .toList();
    }
}
