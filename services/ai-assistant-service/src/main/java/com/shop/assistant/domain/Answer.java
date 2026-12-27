package com.shop.assistant.domain;

import com.shop.assistant.domain.ProductReviews.Review;

import java.util.List;

/**
 * What the customer sees: the text, and the real data for it (product cards, help texts and orders).
 * reviews are the original texts behind a summary of reviews.
 * quoteId is the prepared order that the customer can confirm, or null.
 * supportDraft is the prepared question to our team. The customer can change and send it. It is null if we offer no support.
 * signInNeeded: a guest asked for something of an account, for example an order.
 * comparison has the lines of the table if the customer compares the products. Else it is empty.
 */
public record Answer(String text, List<Product> products, List<Source> sources, List<Order> orders,
                     List<Review> reviews, String quoteId, String supportDraft, List<ComparisonRow> comparison,
                     boolean signInNeeded) {

    public static Answer withProducts(String text, List<Product> products) {
        return new Answer(text, products, List.of(), List.of(), List.of(), null, null, List.of(), false);
    }

    public static Answer withComparison(String text, List<Product> products, List<ComparisonRow> comparison) {
        return new Answer(text, products, List.of(), List.of(), List.of(), null, null, comparison, false);
    }

    public static Answer withReviews(String text, Product product, List<Review> reviews) {
        return new Answer(text, List.of(product), List.of(), List.of(), reviews, null, null, List.of(), false);
    }

    public static Answer withSources(String text, List<Source> sources) {
        return new Answer(text, List.of(), sources, List.of(), List.of(), null, null, List.of(), false);
    }

    public static Answer withOrders(String text, List<Order> orders) {
        return new Answer(text, List.of(), List.of(), orders, List.of(), null, null, List.of(), false);
    }

    public static Answer withPreparedOrder(String text, String quoteId) {
        return new Answer(text, List.of(), List.of(), List.of(), List.of(), quoteId, null, List.of(), false);
    }

    /** The same answer, and the customer can also ask our team. */
    public Answer withSupport(String draft) {
        return new Answer(text, products, sources, orders, reviews, quoteId, draft, comparison, signInNeeded);
    }

    public static Answer withSignIn(String text) {
        return new Answer(text, List.of(), List.of(), List.of(), List.of(), null, null, List.of(), true);
    }
}
