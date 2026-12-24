package com.shop.assistant.application;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the price limit from the question, for example 60000 from "laptop under 60,000".
 * In our tests the model often forgot the limit. A rule that must always work belongs in code.
 */
public final class PriceLimit {

    private static final Pattern LIMIT = Pattern.compile(
            "\\b(?:under|below|less than|up to|within|at most|maximum|max)\\s*(?:of\\s*)?(?:₹|rs\\.?|inr)?\\s*"
                    + "(\\d[\\d,]*)(k\\b)?",
            Pattern.CASE_INSENSITIVE);

    /** A smaller number is not a price here, for example "under 2 kg". */
    private static final BigDecimal SMALLEST_PRICE = new BigDecimal(1000);

    private PriceLimit() {
    }

    /** Returns null if there is no limit. */
    public static BigDecimal find(String question) {
        Matcher limits = LIMIT.matcher(question);
        while (limits.find()) {
            BigDecimal price = new BigDecimal(limits.group(1).replace(",", ""));
            if (limits.group(2) != null) {
                price = price.multiply(new BigDecimal(1000)); // "60k"
            }
            if (price.compareTo(SMALLEST_PRICE) >= 0) {
                return price;
            }
        }
        return null;
    }
}
