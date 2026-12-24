package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The customer clearly wants to buy something, for example "I want to buy it" or "Order two of these".
 * We are strict here: without a clear wish we do not prepare an order.
 */
public record BuyQuestion(String question, boolean meansLastProduct) {

    /** Our answer if there are several products. The next message of the customer is then a product name. */
    public static final String WHICH_ONE = "Which one do you want to buy? Please write the full name.";

    private static final String NUMBER = "\\d+|one|two|three|four|five|six|seven|eight|nine|ten";
    private static final List<String> NUMBER_WORDS =
            List.of("one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten");

    private static final Pattern WANTS_TO_BUY = Pattern.compile(
            "^(please |yes,? )?(buy|order)\\b"
                    + "|\\b(want|like|going) to (buy|order)\\b"
                    + "|\\bprepare (an|the|my) order\\b"
                    + "|\\b(buy|order|take|want) (it|this|these|them|that)\\b"
                    + "|\\b(buy|order|take|want) (" + NUMBER + ") of (it|this|these|them|that)\\b",
            Pattern.CASE_INSENSITIVE);

    /** "How can I order?", "I do not want it", "Did I order this?", "What if I buy two?" */
    private static final Pattern NO_CLEAR_WISH = Pattern.compile(
            "\\b(how|what|when|where|why|which|if|can i|should i|did|not|cancel|return)\\b|n't\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern LAST_PRODUCT = Pattern.compile(
            "\\b(it|this|these|them|that)\\b", Pattern.CASE_INSENSITIVE);

    /** The number after the verb ("buy 2"), before "of these", or in "2 pieces". "500 g" is not a quantity. */
    private static final Pattern QUANTITY = Pattern.compile(
            "\\b(?:buy|order|take|want|need) (" + NUMBER + ")\\b(?! ?(?:kg|g|grams?|ml|l|lit(?:re|er)s?)\\b)"
                    + "|\\b(" + NUMBER + ") (?:of (?:it|this|these|them|that)|pieces?|units?)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Returns null if the customer does not clearly want to buy. */
    public static BuyQuestion find(String question, List<ChatMessage> oldMessages) {
        if (NO_CLEAR_WISH.matcher(question).find()) {
            return null;
        }
        if (WANTS_TO_BUY.matcher(question).find()) {
            return new BuyQuestion(question, LAST_PRODUCT.matcher(question).find());
        }
        // The answer to "Which one?". The quantity was in the question before
        int size = oldMessages.size();
        if (size >= 2 && oldMessages.get(size - 1).text().equals(WHICH_ONE)) {
            return new BuyQuestion(oldMessages.get(size - 2).text() + " " + question, false);
        }
        return null;
    }

    /** 1 if the customer did not say a number. The name can have a number too, so we remove it first. */
    public int getQuantity(String productName) {
        String text = question.toLowerCase().replace(productName.toLowerCase(), "");
        Matcher quantity = QUANTITY.matcher(text);
        if (!quantity.find()) {
            return 1;
        }
        String number = quantity.group(1) != null ? quantity.group(1) : quantity.group(2);
        if (NUMBER_WORDS.contains(number)) {
            return NUMBER_WORDS.indexOf(number) + 1;
        }
        return number.length() > 3 ? 999 : Integer.parseInt(number); // too many, so the shop says no
    }
}
