package com.shop.assistant.domain;

import java.util.List;

/** One line of a comparison, for example "Price" with "₹56" and "₹190". The values are in the order of the products. */
public record ComparisonRow(String title, List<String> values) {
}
