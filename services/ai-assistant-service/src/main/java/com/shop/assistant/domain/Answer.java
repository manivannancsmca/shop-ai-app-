package com.shop.assistant.domain;

import java.util.List;

/** What the customer sees: the text, and the products as cards with the real price and stock. */
public record Answer(String text, List<Product> products) {
}
