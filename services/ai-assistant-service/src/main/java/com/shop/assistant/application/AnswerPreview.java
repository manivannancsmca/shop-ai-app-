package com.shop.assistant.application;

import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows an answer sentence by sentence, while the model is still writing.
 * We never show the raw text of the model: "It costs only ₹1" could be on the screen before we check it.
 * So we wait for the end of a sentence, and show it only if the text until there passes our checks.
 */
public class AnswerPreview {

    /** A new sentence starts with a big letter. So "4.3" and "Rs. 50" are not the end of a sentence. */
    private static final Pattern END_OF_SENTENCE = Pattern.compile("[.!?](?=\\s+\\p{Lu})");

    private final AnswerListener listener;
    private final Predicate<String> isSafe;
    private String checked = "";
    private String shown = "";

    /** isSafe must use the same checks as the final answer. */
    public AnswerPreview(AnswerListener listener, Predicate<String> isSafe) {
        this.listener = listener;
        this.isSafe = isSafe;
    }

    /** text is everything that the model wrote until now. */
    public void modelWrote(String text) {
        String sentences = getFullSentences(text);
        if (!sentences.equals(checked)) {
            checked = sentences;
            if (isSafe.test(sentences)) {
                shown = sentences;
            }
        }
        listener.update(shown);
    }

    private String getFullSentences(String text) {
        int end = 0;
        Matcher ends = END_OF_SENTENCE.matcher(text);
        while (ends.find()) {
            end = ends.end();
        }
        return text.substring(0, end).strip();
    }
}
