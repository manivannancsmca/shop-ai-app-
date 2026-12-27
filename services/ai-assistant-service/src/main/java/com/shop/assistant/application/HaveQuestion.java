package com.shop.assistant.application;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Do you have rice?" Our search knows this, so our code writes the answer and not the model:
 * this is faster, and the model sometimes forgot to search.
 */
final class HaveQuestion {

    /** Only short questions with nothing else in them. "Do you have rice under 200 rupees?" is for the model. */
    private static final Pattern DO_YOU_HAVE = Pattern.compile(
            "do you (?:have|sell) (?:(?:any|some|the|an?) )?([a-z]+(?: [a-z]+){0,2})\\s*\\?*", Pattern.CASE_INSENSITIVE);

    private HaveQuestion() {
    }

    /** Returns "rice", or null if the customer asks for something else. */
    static String findProduct(String question) {
        Matcher matcher = DO_YOU_HAVE.matcher(question.strip());
        return matcher.matches() ? matcher.group(1) : null;
    }
}
