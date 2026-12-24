package com.shop.assistant.domain;

import java.util.List;

/** What the customer sees: the text, the products as cards with the real price and stock, and the sources. */
public record Answer(String text, List<Product> products, List<Source> sources) {
}
