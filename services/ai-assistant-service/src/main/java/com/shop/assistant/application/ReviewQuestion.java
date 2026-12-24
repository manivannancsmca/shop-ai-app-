package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;

import java.util.List;
import java.util.regex.Pattern;

/**
 * The customer wants to know what other customers think, for example "What do customers say about it?".
 * wantsToWrite: the customer asks how to write a review, for example "Can I write a review?".
 */
public record ReviewQuestion(String question, boolean meansLastProduct, boolean wantsToWrite) {

    private static final Pattern ABOUT_REVIEWS = Pattern.compile(
            "\\b(reviews?|ratings?|how many stars)\\b"
                    + "|\\b(customers?|buyers?|people|others|users?) (\\w+ )?(say|think|like|complain|write|wrote)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern WANTS_TO_WRITE = Pattern.compile(
            "\\bi\\b.*\\b(write|leave|give|add|change|edit|delete)\\b.*\\b(reviews?|ratings?|stars)\\b|\\bmy review\\b",
            Pattern.CASE_INSENSITIVE);

    /** "Which laptop has the best reviews?" needs a search. */
    private static final Pattern OTHER_QUESTION = Pattern.compile("\\b(best|highest|top)\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern LAST_PRODUCT = Pattern.compile(
            "\\b(it|this|these|them|they|that)\\b"
                    + "|^what do (customers|buyers|people|others|users) (say|think)\\W*$"
                    + "|^(show |read |are there |any )?(me )?(the |any )?reviews\\W*$",
            Pattern.CASE_INSENSITIVE);

    /** "And the battery?" after a question about reviews. */
    private static final Pattern ASKS_MORE = Pattern.compile("^(and|what about|how about)\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern NOT_IN_REVIEWS = Pattern.compile(
            "\\b(price|much|cheaper|cost|stock|available|return|refund|warranty|deliver\\w*|pay|buy|order)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final int SHORT_QUESTION = 8; // words

    /** Returns null if the question is not about reviews. */
    public static ReviewQuestion find(String question, List<ChatMessage> oldMessages) {
        ReviewQuestion last = null;
        for (ChatMessage message : oldMessages) {
            if (message.fromCustomer()) {
                last = find(message.text(), last);
            }
        }
        return find(question, last);
    }

    private static ReviewQuestion find(String question, ReviewQuestion last) {
        if (WANTS_TO_WRITE.matcher(question).find()) {
            return new ReviewQuestion(question, false, true);
        }
        if (OTHER_QUESTION.matcher(question).find()) {
            return null;
        }
        if (ABOUT_REVIEWS.matcher(question).find()) {
            return new ReviewQuestion(question, LAST_PRODUCT.matcher(question).find(), false);
        }
        boolean isShort = question.split("\\s+").length <= SHORT_QUESTION;
        if (last != null && isShort && ASKS_MORE.matcher(question).find() && !NOT_IN_REVIEWS.matcher(question).find()) {
            return new ReviewQuestion(question, true, false);
        }
        return null;
    }
}
