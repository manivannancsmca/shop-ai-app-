package com.shop.assistant.application;

import com.shop.assistant.domain.Evidence;

import java.util.regex.Pattern;

/**
 * "I opened the pack. Can I return it?" or "The pack is broken. What can I do?" Our rules have conditions, and in our tests the small model often
 * wrote only half of them. So the model only finds the rule, and our code shows its full text.
 */
final class PermissionQuestion {

    private static final Pattern ASKS_IF_ALLOWED =
            Pattern.compile("(?<!\\b(how|where|when|what|which|who) )\\b((can|may|could) (i|we)|is it possible to"
                    + "|am i allowed to|what (can|should|must) i do)\\b", Pattern.CASE_INSENSITIVE);

    private static final int LONGEST_RULE = 400; // letters. Nobody reads a longer text in a chat

    private PermissionQuestion() {
    }

    /** "How can I pay?" does not ask if it is allowed. */
    static boolean matches(String question) {
        return ASKS_IF_ALLOWED.matcher(question).find();
    }

    /** If the text is too long, we show the answer of the model. */
    static String answer(String answerOfModel, Evidence rule) {
        return rule.text().length() > LONGEST_RULE ? answerOfModel : rule.text().strip();
    }
}
