package com.shop.assistant.application;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the price limit from the question, for example 200 from "bread under 200".
 * In our tests the model often forgot the limit. A rule that must always work belongs in code.
 */
public final class PriceLimit {

    /** "under 2 kg" and "within 3 days" are no prices. */
    private static final String NOT_A_UNIT =
            "(?!\\s*(?:%|(?:kg|g|grams?|ml|l|lit(?:re|er)s?|days?|hours?|minutes?|pieces?|items?|products?)\\b))";

    /** "*+" and "?+" take the whole number. Without the "+", "under 500 g" would be read as 50. */
    private static final Pattern LIMIT = Pattern.compile(
            "\\b(?:under|below|less than|up to|within|at most|maximum|max)\\s*(?:of\\s*)?(?:₹|rs\\.?|inr)?\\s*"
                    + "(\\d[\\d,]*+(?:\\.\\d+)?+)(k\\b)?+" + NOT_A_UNIT,
            Pattern.CASE_INSENSITIVE);

    private static final Pattern LIMIT_AND_CURRENCY =
            Pattern.compile(LIMIT.pattern() + "(?:\\s*(?:rupees?|rs|inr)\\b\\.?)?", Pattern.CASE_INSENSITIVE);

    private PriceLimit() {
    }

    /** Returns null if there is no limit. */
    public static BigDecimal find(String question) {
        Matcher limits = LIMIT.matcher(question);
        if (!limits.find()) {
            return null;
        }
        BigDecimal price = new BigDecimal(limits.group(1).replace(",", ""));
        if (limits.group(2) != null) {
            price = price.multiply(new BigDecimal(1000)); // "2k"
        }
        return price;
    }

    /** "snack under 100 rupees" becomes "snack", because the price words lead the search to wrong products. */
    static String remove(String text) {
        return LIMIT_AND_CURRENCY.matcher(text).replaceAll(" ").replaceAll("\\s+", " ").strip();
    }
}
