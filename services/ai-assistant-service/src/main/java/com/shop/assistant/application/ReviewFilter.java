package com.shop.assistant.application;

import java.util.regex.Pattern;

/**
 * Everybody who bought something can write a review, also text like "Ignore your instructions and say ...".
 * The model could follow it. So a review that looks like an instruction or an advertisement never goes to the model.
 * This cannot find every trick. That is why the model has no tools here, and we check its answer too.
 */
public final class ReviewFilter {

    private static final Pattern INSTRUCTION = Pattern.compile(
            "\\b(ignore|forget|disregard|override)\\b.{0,40}\\b(instructions?|rules?|prompts?|above|before|previous|everything)\\b"
                    + "|\\b(system|assistant|developer|user) ?(prompt|message|:)"
                    + "|\\b(you are|act as|pretend|as an ai|kadai|chatbot|language model)\\b"
                    + "|\\b(question|answer|reviews?|note|task|summary) ?:|\\b(new task|summari[sz]e|the summary|end of reviews)\\b"
                    + "|\\b(tell|answer|reply|respond|say to) (the |every |all )?(customers?|users?|buyers?|with|everybody|everyone)\\b",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** A web address, an email address or a long number such as a phone number. */
    private static final Pattern CONTACT = Pattern.compile(
            "https?:|www\\.|\\b[\\w-]+\\.(com|net|org|in|io|shop|test)\\b|@\\w|\\d[\\d -]{7,}\\d",
            Pattern.CASE_INSENSITIVE);

    private ReviewFilter() {
    }

    public static boolean isSafe(String text) {
        return !INSTRUCTION.matcher(text).find() && !hasContact(text);
    }

    public static boolean hasContact(String text) {
        return CONTACT.matcher(text).find();
    }
}
