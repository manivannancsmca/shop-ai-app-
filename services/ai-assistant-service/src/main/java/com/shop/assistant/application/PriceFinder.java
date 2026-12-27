package com.shop.assistant.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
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
    /** "Around 100" is 80 to 120. */
    private static final BigDecimal A_BIT_LESS = new BigDecimal("0.8");
    private static final BigDecimal A_BIT_MORE = new BigDecimal("1.2");

    /** Many people write it wrong: "ruppes", "rupess", "rupies". */
    private static final String RUPEE_WORD = "(?:ru+p+[ei][a-z]{0,3}|rs\\b\\.?|inr|bucks?)";
    static final Pattern RUPEES = Pattern.compile(RUPEE_WORD, Pattern.CASE_INSENSITIVE);

    /** "fifty", "one hundred" or "two hundred and fifty". The place in the list is the number. */
    private static final List<String> SMALL_NUMBERS = List.of(
            "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine");
    private static final List<String> TENS = List.of(
            "", "ten", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety");
    private static final String TEN_WORD = "(ten|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)";
    private static final Pattern NUMBER_IN_WORDS = pattern(
            "\\b(?:(?:(a|one|two|three|four|five|six|seven|eight|nine) )?(hundred|thousand)(?: (?:and )?" + TEN_WORD + ")?|"
                    + TEN_WORD + ")\\b");

    /** For example "₹1,500", "₹ 75", "Rs. 99.50", "150 ruppes", "2k" or "150/-". */
    private static String amount(String name) {
        return "(?<" + name + "Sign>(?:₹|\\brs\\.?|\\binr) ?)?(?<" + name + ">\\d[\\d,]{0,11}(?:\\.\\d{1,2})?)(?<" + name + "K>k\\b)?(?<" + name + "Dash>/-)?"
                + "(?<" + name + "Word> ?(?:" + RUPEE_WORD + "\\b|₹))?";
    }

    private static final Pattern RANGE = pattern("(?:\\b(?:(?<between>betwee?n|range(?: of| from| between)?)|from) )?"
            + amount("a") + " ?(?:-|–|\\bto\\b|\\band\\b) ?" + amount("b"));
    /** "not more than" must come before "more than". */
    private static final Pattern LIMIT = pattern("(?:(?<max>\\b(?:(?:not|no|don't|doesn't)(?: cost(?:ing)?)? (?:more than|above|over)|up ?to|at most"
            + "|maximum|max|within)|<=)"
            + "|(?<min>\\b(?:not less than|no less than|not below|not under|at least|minimum|min|starting (?:at|from)|from)|>=)"
            + "|(?<below>\\b(?:bell?ow|under|beneath|(?:less|lesser|lower|cheaper|smaller) ?(?:than|then))|<)"
            + "|(?<above>\\b(?:above|over|beyond|(?:more|greater|higher|bigger|costlier|(?:more )?expensive) ?(?:than|then))|>)"
            + "|(?<around>\\b(?:around|approximately|approx\\.?|roughly|nearly|almost|near|close to|(?<!what |how )about))"
            + "|(?<exact>\\b(?:exactly|costs?|costing|at|for)))"
            + " ?(?:of )?" + amount("a"));
    private static final Pattern LIMIT_AFTER = pattern(amount("a")
            + " (?:or|and) (?:(?<max>less|below|under|lower|cheaper)|(?<min>more|above|over|higher))\\b");
    /** "99 rupees" without another word. */
    private static final Pattern ONLY_PRICE = pattern(amount("a"));
    private static final Pattern CHEAPEST_WORDS = pattern("\\b(?:cheap|cheapest|least expensive|low(?:est)?[- ]priced?)\\b");
    private static final Pattern EXPENSIVE_WORDS = pattern("\\b(?:most expensive|costly|costliest|high(?:est)?[- ]priced?)\\b");

    private static final Pattern PRICE_WORD = pattern("\\b(?:prices?|priced|costs?|costing|cheaper|costlier|expensive)\\b");
    private static final Pattern THINGS_WITH_PRICE = pattern("\\b(?:products?|prodcts?|items?|orders?|payments?|refunds?|returns?)\\b");
    /** With one of these words, a number without "rupees" is probably not a price. */
    private static final Pattern OTHER_NUMBER = pattern(
            "\\b(?:stock|left|available|quantity|pieces?|pcs|units?|warehouse|sold|stars?|rat(?:ed|ings?)|times)\\b");
    /** After a price comes the end, or a small word. "5 kg" and "10 pieces" are something else. */
    private static final Pattern END_OF_PRICE = pattern("\\s*(?:$|[?.!,;)]|(?:and|or|but|do|does|are|is|in|for|only|we|please"
            + "|this|last|today|yesterday|since|from|of|by|on|now)\\b)");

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
        String text = writeDigits(question.replace('’', '\'').replaceAll("\\s+", " "));
        String order = CHEAPEST_WORDS.matcher(text).find() ? CHEAPEST
                : EXPENSIVE_WORDS.matcher(text).find() ? MOST_EXPENSIVE : null;
        String rest = EXPENSIVE_WORDS.matcher(CHEAPEST_WORDS.matcher(text).replaceAll(" ")).replaceAll(" ");

        boolean canBePrice = PRICE_WORD.matcher(text).find()
                || (isAboutProducts || THINGS_WITH_PRICE.matcher(text).find()) && !OTHER_NUMBER.matcher(text).find();
        BigDecimal min = null;
        BigDecimal max = null;
        for (Pattern pattern : new Pattern[]{RANGE, LIMIT_AFTER, LIMIT, ONLY_PRICE}) {
            if (pattern == ONLY_PRICE && (min != null || max != null)) {
                break;
            }
            Matcher found = pattern.matcher(rest);
            StringBuilder other = new StringBuilder();
            while (found.find()) {
                if (!isPrice(found, pattern, canBePrice, rest)) {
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

    /** "two hundred and fifty" -> "250" */
    private static String writeDigits(String text) {
        return NUMBER_IN_WORDS.matcher(text).replaceAll(found -> {
            if (found.group(4) != null) return String.valueOf(10 * findPlace(TENS, found.group(4)));
            int number = Math.max(1, findPlace(SMALL_NUMBERS, found.group(1))); // "a hundred" and "hundred" are 100
            int tens = 10 * findPlace(TENS, found.group(3));
            return String.valueOf(number * (found.group(2).equalsIgnoreCase("hundred") ? 100 : 1000) + tens);
        });
    }

    private static int findPlace(List<String> words, String word) {
        return word == null ? 0 : words.indexOf(word.toLowerCase());
    }

    private static boolean isPrice(Matcher found, Pattern pattern, boolean canBePrice, String text) {
        if (hasRupees(found, "a") || pattern == RANGE && hasRupees(found, "b")) {
            return true;
        }
        boolean isClear = pattern == RANGE ? found.group("between") != null || !canBeDate(read(found, "b")) : pattern != ONLY_PRICE;
        return canBePrice && isClear && END_OF_PRICE.matcher(text).region(found.end(), text.length()).lookingAt();
    }

    /** "From 1 to 5" can be days, and "from 2025 to 2026" can be years. But "from 100 to 200" is clear enough. */
    private static boolean canBeDate(BigDecimal number) {
        return number.intValue() <= 31 || number.intValue() / 100 == 20;
    }

    private static boolean hasRupees(Matcher found, String name) {
        return found.group(name + "Sign") != null || found.group(name + "Dash") != null || found.group(name + "Word") != null;
    }

    private static BigDecimal findMin(Matcher found, Pattern pattern) {
        if (pattern == ONLY_PRICE) return read(found, "a");
        if (found.group("min") != null) return read(found, "a");
        if (pattern == LIMIT_AFTER) return null;
        if (found.group("exact") != null) return read(found, "a");
        if (found.group("around") != null) return read(found, "a").multiply(A_BIT_LESS).setScale(0, RoundingMode.HALF_UP);
        return found.group("above") == null ? null : read(found, "a").add(SMALLEST_COIN);
    }

    private static BigDecimal findMax(Matcher found, Pattern pattern) {
        if (pattern == ONLY_PRICE) return read(found, "a");
        if (found.group("max") != null) return read(found, "a");
        if (pattern == LIMIT_AFTER) return null;
        if (found.group("exact") != null) return read(found, "a");
        if (found.group("around") != null) return read(found, "a").multiply(A_BIT_MORE).setScale(0, RoundingMode.HALF_UP);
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
