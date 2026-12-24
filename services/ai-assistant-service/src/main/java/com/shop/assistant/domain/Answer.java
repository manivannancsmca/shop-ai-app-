package com.shop.assistant.domain;

import java.util.List;

/** What the customer sees: the text, and the real data for it (product cards, help texts and orders). */
public record Answer(String text, List<Product> products, List<Source> sources, List<Order> orders) {

    public static Answer withProducts(String text, List<Product> products) {
        return new Answer(text, products, List.of(), List.of());
    }

    public static Answer withSources(String text, List<Source> sources) {
        return new Answer(text, List.of(), sources, List.of());
    }

    public static Answer withOrders(String text, List<Order> orders) {
        return new Answer(text, List.of(), List.of(), orders);
    }
}
