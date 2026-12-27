package com.shop.assistant.application;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Finds typing mistakes in the words that say what a question is about: "oders" is "orders". */
final class TopicWords {

    private static final List<String> WORDS = List.of("order", "orders", "customer", "customers", "payment", "payments",
            "product", "products", "return", "returns", "refund", "refunds", "review", "reviews", "coupon", "coupons",
            "stock", "sales", "revenue", "visitor", "visitors", "delivery", "deliveries", "alert", "alerts",
            "message", "messages", "document", "documents", "question", "questions", "yesterday");
    /** Many people write it like this, but it is more than one mistake. */
    private static final Map<String, String> OTHER_MISTAKES = Map.of("costumer", "customer", "costumers", "customers");
    /** Only one letter is different, but these can be products: "massage oil" has nothing to do with messages. */
    private static final Set<String> REAL_WORDS = Set.of("massage", "produce", "sock");
    /** In a short word, another letter is often another word: "stick" is not "stock", and "scales" is not "sales". */
    private static final int LONG_WORD = 6;

    private TopicWords() {
    }

    /** Returns the same word if it has no typing mistake that we know. */
    static String correct(String typed) {
        String word = typed.toLowerCase(Locale.ROOT);
        if (WORDS.contains(word) || REAL_WORDS.contains(word)) {
            return typed;
        }
        if (OTHER_MISTAKES.containsKey(word)) {
            return keepFirstLetter(typed, OTHER_MISTAKES.get(word));
        }
        return WORDS.stream().filter(right -> hasOneMistake(word, right)).findFirst()
                .map(right -> keepFirstLetter(typed, right)).orElse(typed);
    }

    /** "Test Custmer" is a name, so it must become "Test Customer" with a big letter. The first letter is always right. */
    private static String keepFirstLetter(String typed, String right) {
        return typed.charAt(0) + right.substring(1);
    }

    /** We cut off the same letters at the start and at the end. "oders" and "orders" -> "" and "r" */
    private static boolean hasOneMistake(String typed, String right) {
        int shorter = Math.min(typed.length(), right.length());
        int start = 0;
        while (start < shorter && typed.charAt(start) == right.charAt(start)) {
            start++;
        }
        int end = 0;
        while (end < shorter - start && typed.charAt(typed.length() - 1 - end) == right.charAt(right.length() - 1 - end)) {
            end++;
        }
        if (start == 0) { // the first letter must be right
            return false;
        }
        String typedPart = typed.substring(start, typed.length() - end);
        String rightPart = right.substring(start, right.length() - end);
        boolean isMissing = typedPart.isEmpty() && rightPart.length() == 1;
        boolean isSwapped = typedPart.length() == 2 && rightPart.contentEquals(new StringBuilder(typedPart).reverse());
        boolean isWrongOrTooMany = typedPart.length() == 1 && rightPart.length() <= 1 && right.length() >= LONG_WORD;
        return isMissing || isSwapped || isWrongOrTooMany;
    }
}
