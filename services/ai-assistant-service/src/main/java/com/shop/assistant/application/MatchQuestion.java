package com.shop.assistant.application;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "What goes well with the rice?"
 * productText is the part with the product, here "the rice". The other words would only disturb the search.
 */
public record MatchQuestion(String productText) {

    private static final Pattern GOES_WITH = Pattern.compile(
            "\\b(?:go(?:es)?|pairs?|fits?|works?|tastes?|match(?:es)?|combined?|served?) (?:\\w+ ){0,2}with\\b(.*)"
                    + "|\\b(?:eat|drink|serve|cook|use|buy|order|need|have) (?:\\w+ )?with\\b(.*)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** "Can I order with UPI?" and "What is wrong with my order?" ask for something else. */
    private static final Pattern STARTS_LIKE_A_MATCH = Pattern.compile(
            "^(and )?(what|which|does|do|is|are|show|find|something)\\b", Pattern.CASE_INSENSITIVE);

    /** Returns null if the question is about something else. */
    public static MatchQuestion find(String question) {
        String text = question.strip();
        Matcher goesWith = GOES_WITH.matcher(text);
        if (!STARTS_LIKE_A_MATCH.matcher(text).find() || !goesWith.find()) {
            return null;
        }
        String productText = goesWith.group(1) != null ? goesWith.group(1) : goesWith.group(2);
        productText = productText.replaceAll("[?!.]+$", "").strip();
        return productText.isEmpty() ? null : new MatchQuestion(productText);
    }
}
