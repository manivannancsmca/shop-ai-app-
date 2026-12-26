package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A question about the orders of the customer, for example "Where is my order?".
 * earlierQuestion is empty if the question makes sense alone. orderNumber is null if there is none.
 * onlyNewest: "my order" means the newest order. In our tests the model often took another one.
 */
public record OrderQuestion(String question, String earlierQuestion, String orderNumber, boolean onlyNewest) {

    private static final Pattern ORDER_NUMBER = Pattern.compile("\\bKD-\\d+\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern MY_ORDER = Pattern.compile(
            "\\bKD-\\d+\\b|\\bdid i (order|buy|pay)\\b"
                    + "|\\b(my|where is the|where's the) (\\w+ )?(orders?|parcels?|packages?|delivery|tracking)\\b",
            Pattern.CASE_INSENSITIVE);

    /** One order, and not "my orders" or "What did I order?". */
    private static final Pattern ONE_ORDER = Pattern.compile(
            "\\b(my|the) (\\w+ )?(order|parcel|package|delivery|tracking)\\b", Pattern.CASE_INSENSITIVE);

    /** Only "Show my orders", and not "Show my orders from May". */
    private static final Pattern LIST = Pattern.compile(
            "^(please )?((can|could) you )?((show|list|give|see|view)( me)? )?(all )?(of )?my (\\w+ )?orders( please)?[.!?]*$",
            Pattern.CASE_INSENSITIVE);

    /** "Can I return my order?" and "How fast do you pack my order?" are questions about our rules. */
    private static final Pattern ABOUT_RULES = Pattern.compile(
            "\\b(can i|may i|how (do|can|long|fast)|cancel|return|if)\\b", Pattern.CASE_INSENSITIVE);

    /** "When will it arrive?" is about an order only if the question before was about an order. */
    private static final Pattern ASKS_MORE = Pattern.compile(
            "\\b(it|they|them|that|this one)\\b|^and\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern WHERE = Pattern.compile("\\bwhere( is| are|'s|’s)\\b", Pattern.CASE_INSENSITIVE);

    /** The usual typing mistakes in the words that we look for. None of them is another English word. */
    private static final Map<String, String> TYPING_MISTAKES = Map.of(
            "oder|ordr|odrer|oredr|orde|ordder|orderr", "order",
            "parsel|parcle|pacel|parcell|percel", "parcel",
            "pakage|packge|pacakge|packege", "package",
            "delivry|delivary|delievery|dilivery", "delivery",
            "traking|trackng|trakcing", "tracking");

    private static final int SHORT_QUESTION = 8; // words

    /** The customer wants to see the orders, and asks nothing about them. */
    public boolean asksForList() {
        return LIST.matcher(question.strip()).matches();
    }

    /** "Where is my order?" The status of the order always answers this. */
    public boolean asksWhere() {
        return WHERE.matcher(question).find();
    }

    /** Returns null if the question is not about orders. */
    public static OrderQuestion find(String question, List<ChatMessage> oldMessages) {
        OrderQuestion last = null;
        for (ChatMessage message : oldMessages) {
            if (message.fromCustomer()) {
                last = find(message.text(), last);
            }
        }
        return find(question, last);
    }

    /** "Where is my oder?" becomes "Where is my order?" */
    private static String correct(String question) {
        for (var mistake : TYPING_MISTAKES.entrySet()) {
            question = question.replaceAll("(?i)\\b(" + mistake.getKey() + ")(s?)\\b", mistake.getValue() + "$2");
        }
        return question;
    }

    private static OrderQuestion find(String text, OrderQuestion last) {
        String question = correct(text);
        if (ABOUT_RULES.matcher(question).find()) {
            return null;
        }
        Matcher number = ORDER_NUMBER.matcher(question);
        if (number.find()) {
            return new OrderQuestion(question, "", number.group().toUpperCase(), false);
        }
        if (MY_ORDER.matcher(question).find()) {
            return new OrderQuestion(question, "", null, ONE_ORDER.matcher(question).find());
        }
        boolean isShort = question.split("\\s+").length <= SHORT_QUESTION;
        if (last != null && isShort && ASKS_MORE.matcher(question).find()) {
            return new OrderQuestion(question, last.question(), last.orderNumber(), last.onlyNewest());
        }
        return null;
    }
}
