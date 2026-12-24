package com.shop.assistant.domain;

import com.shop.assistant.domain.ProductReviews.Review;

import java.util.List;

/**
 * What the customer sees: the text, and the real data for it (product cards, help texts and orders).
 * reviews are the original texts behind a summary of reviews.
 * quoteId is the prepared order that the customer can confirm, or null.
 */
public record Answer(String text, List<Product> products, List<Source> sources, List<Order> orders,
                     List<Review> reviews, String quoteId) {

    public static Answer withProducts(String text, List<Product> products) {
        return new Answer(text, products, List.of(), List.of(), List.of(), null);
    }

    public static Answer withReviews(String text, Product product, List<Review> reviews) {
        return new Answer(text, List.of(product), List.of(), List.of(), reviews, null);
    }

    public static Answer withSources(String text, List<Source> sources) {
        return new Answer(text, List.of(), sources, List.of(), List.of(), null);
    }

    public static Answer withOrders(String text, List<Order> orders) {
        return new Answer(text, List.of(), List.of(), orders, List.of(), null);
    }

    public static Answer withPreparedOrder(String text, String quoteId) {
        return new Answer(text, List.of(), List.of(), List.of(), List.of(), quoteId);
    }
}
