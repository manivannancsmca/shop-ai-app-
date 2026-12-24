package com.shop.assistant.domain;

/** An offer that the customer can accept on the website. If there is a problem, there is no quoteId. */
public record PreparedOrder(String quoteId, String problem) {
}
