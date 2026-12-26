package com.shop.productquery.application;

/**
 * One row under the search box.
 * corrected: no product has the letters that the customer typed. This is the closest one, for a typing mistake.
 */
public record Suggestion(SuggestionType type, String text, boolean corrected) {
}
