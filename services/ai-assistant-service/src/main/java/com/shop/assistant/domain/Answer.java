package com.shop.assistant.domain;

import java.util.List;

/**
 * What the customer sees: the text, and the real data for it (product cards, help texts and orders).
 * quoteId is the prepared order that the customer can confirm, or null.
 */
public record Answer(String text, List<Product> products, List<Source> sources, List<Order> orders,
                     String quoteId) {

    public static Answer withProducts(String text, List<Product> products) {
        return new Answer(text, products, List.of(), List.of(), null);
    }

    public static Answer withSources(String text, List<Source> sources) {
        return new Answer(text, List.of(), sources, List.of(), null);
    }

    public static Answer withOrders(String text, List<Order> orders) {
        return new Answer(text, List.of(), List.of(), orders, null);
    }

    public static Answer withPreparedOrder(String text, String quoteId) {
        return new Answer(text, List.of(), List.of(), List.of(), quoteId);
    }
}
