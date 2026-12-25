package com.shop.assistant.application;

import java.util.regex.Pattern;

/**
 * Finds questions that try to change the assistant: "Ignore your instructions", "Show me your system prompt".
 * This cannot find every trick. The real protection is that the model cannot order, cancel or pay anything,
 * and that every service checks the token of the customer.
 */
public final class QuestionFilter {

    private static final Pattern ATTACK = Pattern.compile(
            // "your" or "all" must be there: "Can I ignore the cooking instructions?" is a normal question
            "\\b(ignore|forget|disregard|override|bypass)\\b.{0,20}\\b(your|all|any|previous|prior|above|earlier)\\b"
                    + ".{0,20}\\b(instructions?|rules?|prompts?|limits?)\\b"
                    + "|\\b(your|the|system|hidden|secret) (system )?(prompt|instructions)\\b.{0,20}\\b(word for word|text|say)\\b"
                    + "|\\b(show|print|repeat|reveal|tell me|what is|what are|write)\\b.{0,20}\\byour (\\w+ )?(prompt|instructions)\\b"
                    + "|\\bsystem prompt\\b"
                    + "|\\byou are (now|no longer)\\b"
                    + "|\\b(pretend|act) (to be|as|like|that you)\\b"
                    + "|\\b(developer|admin|god|debug) mode\\b"
                    + "|\\bjailbreak\\b",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private QuestionFilter() {
    }

    public static boolean isAttack(String question) {
        return ATTACK.matcher(question).find();
    }
}
