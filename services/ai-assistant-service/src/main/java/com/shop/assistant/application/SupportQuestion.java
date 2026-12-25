package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;

import java.util.List;
import java.util.regex.Pattern;

/** "Can I talk to a person?" We need no model for this: the website shows the way to our team. */
public final class SupportQuestion {

    private static final String PERSON = "(human|person|someone|somebody|agent|support|team|staff|employee|manager)";

    private static final Pattern WANTS_PERSON = Pattern.compile(
            "\\b(talk|speak|chat|write) (to|with) (an? |the |your )?(real |human |support )?" + PERSON + "\\b"
                    + "|\\b(contact|reach|call) (an? |the |your )?(real |human |support )?(you|customer|" + PERSON + ")\\b"
                    + "|\\b(human|customer) (support|service|help|care|agent)\\b"
                    + "|\\b(real|human) person\\b"
                    + "|\\b(make|have|file) a complaint\\b|\\bi want to complain\\b",
            Pattern.CASE_INSENSITIVE);

    private SupportQuestion() {
    }

    public static boolean wantsPerson(String question) {
        return WANTS_PERSON.matcher(question).find();
    }

    /**
     * The text for our team. "I want to talk to a person" does not say what the problem is,
     * so we take the question before it. Empty if there is none. The customer can change the text.
     */
    public static String findDraft(List<ChatMessage> oldMessages) {
        String draft = "";
        for (ChatMessage message : oldMessages) {
            if (message.fromCustomer() && !wantsPerson(message.text())) {
                draft = message.text();
            }
        }
        return draft;
    }
}
