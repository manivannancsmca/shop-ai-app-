package com.shop.assistant.application;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the price in a question: "below 150 rupees", "between 100 and 200", "the cheapest".
 * A shop has many other numbers: "less than 10 pieces", "below 3 stars" and "the last 7 days" are no prices.
 */
final class PriceFinder {

    static final String CHEAPEST = "CHEAPEST";
    static final String MOST_EXPENSIVE = "MOST_EXPENSIVE";

    private static final BigDecimal SMALLEST_COIN = new BigDecimal("0.01");

    /** Many people write it wrong: "ruppes", "rupess", "rupies". */
    private static final String RUPEE_WORD = "(?:ru+p+[ei][a-z]{0,3}|rs\\b\\.?|inr)";
    static final Pattern RUPEES = Pattern.compile(RUPEE_WORD, Pattern.CASE_INSENSITIVE);

    /** For example "₹1,500", "Rs. 99.50", "150 ruppes", "2k" or "150/-". */
    private static String amount(String name) {
        return "(?<" + name + "Sign>₹|(?:\\brs\\.?|\\binr) ?)?(?<" + name + ">\\d[\\d,]{0,11}(?:\\.\\d{1,2})?)(?<" + name + "K>k\\b)?(?:/-)?"
                + "(?<" + name + "Word> ?(?:" + RUPEE_WORD + "\\b|₹))?";
    }

    private static final Pattern RANGE = pattern("(?:\\b(?:between|from) )?" + amount("a") + " ?(?:-|–|\\bto\\b|\\band\\b) ?"
            + amount("b"));
    /** "not more than" must come before "more than". */
    private static final Pattern LIMIT = pattern("(?:(?<max>\\b(?:not more than|no more than|not above|not over|up ?to|at most"
            + "|maximum|max|within)|<=)"
            + "|(?<min>\\b(?:not less than|no less than|not below|not under|at least|minimum|min|starting (?:at|from)|from)|>=)"
            + "|(?<below>\\b(?:below|under|beneath|(?:less|lesser|lower|cheaper|smaller) (?:than|then))|<)"
            + "|(?<above>\\b(?:above|over|beyond|(?:more|greater|higher|bigger|costlier|(?:more )?expensive) (?:than|then))|>)"
            + "|(?<exact>\\b(?:exactly|costs?|costing|at|for)))"
            + " ?(?:of )?" + amount("a"));
    private static final Pattern LIMIT_AFTER = pattern(amount("a")
            + " (?:or|and) (?:(?<max>less|below|under|lower|cheaper)|(?<min>more|above|over|higher))\\b");
    private static final Pattern CHEAPEST_WORDS = pattern("\\b(?:cheapest|least expensive|lowest[- ]priced?)\\b");
    private static final Pattern EXPENSIVE_WORDS = pattern("\\b(?:most expensive|costliest|highest[- ]priced?)\\b");

    private static final Pattern PRICE_WORD = pattern("\\b(?:prices?|priced|costs?|costing|cheaper|costlier|expensive)\\b");
    private static final Pattern THINGS_WITH_PRICE = pattern("\\b(?:products?|items?|orders?|payments?|refunds?)\\b");
    /** With one of these words, a number without "rupees" is probably not a price. */
    private static final Pattern OTHER_NUMBER = pattern(
            "\\b(?:stock|left|available|quantity|pieces?|pcs|units?|warehouse|sold|stars?|rat(?:ed|ings?)|times|days?|weeks?|months?|years?)\\b");
    /** After a price comes the end, or a small word. "5 kg" and "10 pieces" are something else. */
    private static final Pattern END_OF_PRICE = pattern("\\s*(?:$|[?.!,;)]|(?:and|or|but|do|does|are|is|in|for|only|we|please)\\b)");

    /**
     * @param min the lowest price that is right, or null. "Above 100" is 100.01
     * @param max the highest price that is right, or null. "Below 150" is 149.99
     * @param order CHEAPEST or MOST_EXPENSIVE: which products come first. Null if the question does not say it
     * @param rest the question without the price, because "below" is not the name of a product
     */
    record Price(BigDecimal min, BigDecimal max, String order, String rest) {
    }

    private PriceFinder() {
    }

    /**
     * Returns null if the question has no price.
     *
     * @param isAboutProducts we know it already, so "and below 100?" is a price
     */
    static Price find(String question, boolean isAboutProducts) {
        String text = question.replaceAll("\\s+", " ");
        String order = CHEAPEST_WORDS.matcher(text).find() ? CHEAPEST
                : EXPENSIVE_WORDS.matcher(text).find() ? MOST_EXPENSIVE : null;
        String rest = EXPENSIVE_WORDS.matcher(CHEAPEST_WORDS.matcher(text).replaceAll(" ")).replaceAll(" ");

        boolean canBePrice = PRICE_WORD.matcher(text).find()
                || (isAboutProducts || THINGS_WITH_PRICE.matcher(text).find()) && !OTHER_NUMBER.matcher(text).find();
        BigDecimal min = null;
        BigDecimal max = null;
        for (Pattern pattern : new Pattern[]{RANGE, LIMIT_AFTER, LIMIT}) {
            Matcher found = pattern.matcher(rest);
            StringBuilder other = new StringBuilder();
            while (found.find()) {
                if (!isPrice(found, pattern == RANGE, canBePrice, rest)) {
                    continue;
                }
                BigDecimal low = pattern == RANGE ? read(found, "a").min(read(found, "b")) : findMin(found, pattern);
                BigDecimal high = pattern == RANGE ? read(found, "a").max(read(found, "b")) : findMax(found, pattern);
                BigDecimal newMin = low == null ? min : low;
                BigDecimal newMax = high == null ? max : high;
                if (newMin == null || newMax == null || newMin.compareTo(newMax) <= 0) { // "below 100 or above 500" is nothing
                    min = newMin;
                    max = newMax;
                }
                found.appendReplacement(other, " ");
            }
            rest = found.appendTail(other).toString();
        }
        return min == null && max == null && order == null ? null
                : new Price(min, max, order, rest.replaceAll("\\s+", " ").strip());
    }

    private static boolean isPrice(Matcher found, boolean isRange, boolean canBePrice, String text) {
        if (hasRupees(found, "a") || isRange && hasRupees(found, "b")) {
            return true;
        }
        // "1-5" and "from 1 to 5" can be days, but "between 100 and 200" is clear enough
        boolean isClear = !isRange || found.group().toLowerCase().startsWith("between");
        return canBePrice && isClear && END_OF_PRICE.matcher(text).region(found.end(), text.length()).lookingAt();
    }

    private static boolean hasRupees(Matcher found, String name) {
        return found.group(name + "Sign") != null || found.group(name + "Word") != null;
    }

    private static BigDecimal findMin(Matcher found, Pattern pattern) {
        if (found.group("min") != null) return read(found, "a");
        if (pattern == LIMIT_AFTER) return null;
        if (found.group("exact") != null) return read(found, "a");
        return found.group("above") == null ? null : read(found, "a").add(SMALLEST_COIN);
    }

    private static BigDecimal findMax(Matcher found, Pattern pattern) {
        if (found.group("max") != null) return read(found, "a");
        if (pattern == LIMIT_AFTER) return null;
        if (found.group("exact") != null) return read(found, "a");
        return found.group("below") == null ? null : read(found, "a").subtract(SMALLEST_COIN).max(BigDecimal.ZERO);
    }

    private static BigDecimal read(Matcher found, String name) {
        BigDecimal amount = new BigDecimal(found.group(name).replace(",", ""));
        return found.group(name + "K") == null ? amount : amount.multiply(BigDecimal.valueOf(1000));
    }

    private static Pattern pattern(String text) {
        return Pattern.compile(text, Pattern.CASE_INSENSITIVE);
    }
}
