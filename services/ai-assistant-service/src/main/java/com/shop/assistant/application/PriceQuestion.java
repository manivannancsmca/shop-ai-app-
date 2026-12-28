package com.shop.assistant.application;

import com.shop.assistant.domain.Product;

import java.util.List;
import java.util.regex.Pattern;

/**
 * "How much is the milk?" has one right answer, and it is in our database. So our code writes it,
 * and not the model: this is faster, costs nothing and is never wrong.
 */
final class PriceQuestion {

    private static final Pattern ASKS_FOR_PRICE = Pattern.compile(
            "^(how much (is|are)|how much (does|do) .+ cost|what (does|do) .+ cost"
                    + "|(what is |what's |what are )?(the )?prices? of)\\b", Pattern.CASE_INSENSITIVE);

    /** "How much is the delivery?" and "How much is in one pack?" ask for something else. */
    private static final Pattern NOT_A_PRICE = Pattern.compile(
            "\\b(delivery|shipping|orders?|in|left|cheaper|off)\\b", Pattern.CASE_INSENSITIVE);

    private static final int LONGEST_QUESTION = 8; // words. "How much is the rice, and is it good for biryani?" asks more
    private static final int MAX_PRODUCTS = 2;

    private PriceQuestion() {
    }

    static boolean matches(String question) {
        String text = question.strip().replace('’', '\'');
        return ASKS_FOR_PRICE.matcher(text).find() && !NOT_A_PRICE.matcher(text).find()
                && text.split("\\s+").length <= LONGEST_QUESTION;
    }

    /** Returns null if it is not clear which product the customer means. Then the model must find it. */
    static String answer(List<Product> products) {
        return products.isEmpty() || products.size() > MAX_PRODUCTS ? null : writePrices(products);
    }

    /** "How much is it?" Here we know what the customer means: all products of the last answer. */
    static String writePrices(List<Product> products) {
        List<String> sentences = products.stream()
                .map(product -> "The " + product.name() + " costs ₹" + product.price().stripTrailingZeros().toPlainString() + ".")
                .toList();
        return String.join(" ", sentences);
    }
}
