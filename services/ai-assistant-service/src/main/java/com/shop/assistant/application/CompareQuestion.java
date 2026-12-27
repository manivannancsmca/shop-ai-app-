package com.shop.assistant.application;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The customer compares products, for example "Compare fresh milk and toned milk" or "Compare your teas".
 * parts are the products in the words of the customer. "it" is a product of the last answer. If parts is empty, all of
 * them are meant ("Compare them"). count: "two kinds of rice" are 2.
 * isClear is false for "Which is better, A or B?". This can also be a question about something else.
 */
public record CompareQuestion(String question, List<String> parts, int count, boolean isClear) {

    static final int MAX_PRODUCTS = 4;
    static final String LAST_PRODUCT = "it";

    private static final String BETTER = "(?:cheaper|cheapest|better|best|bigger|biggest|smaller|smallest|healthier|healthiest"
            + "|tastier|stronger|costlier|costliest|(?:more|less|most|least) (?:expensive|costly)|costs? (?:less|more))";

    /** "Compare ...", "... vs ..." and "the difference between ..." */
    private static final Pattern COMPARES = Pattern.compile(
            "\\bcompar(?:e|ed|ing|ison)\\b|\\bversus\\b|\\bv/?s\\b|\\bdifferences? between\\b|\\bdifferent from\\b"
                    + "|\\bdifferences?\\W*$", Pattern.CASE_INSENSITIVE);

    /** "Which is cheaper, A or B?" and "Is A cheaper than B?" */
    private static final Pattern WHICH_IS_BETTER = Pattern.compile(
            "^(?:and )?(?:which|what)\\b.*\\b" + BETTER + "\\b.*\\bor\\b.+|^(?:is|are)\\b.+\\b" + BETTER + " than\\b.+",
            Pattern.CASE_INSENSITIVE);

    /** "Which one is cheaper?" after an answer with products. */
    private static final Pattern WHICH_OF_THEM = Pattern.compile(
            "^(?:and )?which (?:ones? )?(?:of (?:these|them|those|the two|both)(?: \\w+)? )?(?:(?:is|are|has) )?(?:the )?"
                    + BETTER + "(?: one)?\\W*$", Pattern.CASE_INSENSITIVE);

    private static final Pattern BETWEEN_PRODUCTS = Pattern.compile(
            COMPARES.pattern() + "|\\b" + BETTER + "\\b|[,:;]|\\b(?:and|or|with|to|than|against|from|between)\\b",
            Pattern.CASE_INSENSITIVE);

    /** "for biryani" and "under 200 rupees" are not a part of the name. */
    private static final Pattern AFTER_THE_NAME = Pattern.compile(
            "\\b(?:for|under|below|less|up|within|by|in|on|at)\\b.*|\\b\\d+ ?(?:kg|g|ml|l)\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern IT = Pattern.compile("^(?:it|this|that|these|those|them|they)\\b.*",
            Pattern.CASE_INSENSITIVE);

    /** "2 teas", but not "2 kg rice". */
    private static final Pattern COUNT = Pattern.compile("\\b(?:(two|2)|(three|3)|(?:four|4))\\b(?! ?(?:kg|g|ml|l)\\b)",
            Pattern.CASE_INSENSITIVE);

    /** These words say nothing about the product. */
    private static final Set<String> OTHER_WORDS = Set.of(("a an the of all any some both each other others more most you your "
            + "our we i me my us please tell show give say find let can could would will want like need know about is are was do "
            + "does did have has sell what what's whats which who how much many there here hi hello hey kadai price prices cost "
            + "costs quality size sizes stock detail details rating ratings review reviews star stars kind kinds type types "
            + "sort sorts brand brands variety varieties different product products item items one ones two three four 2 3 4 "
            + "side quick quickly now also too then difference differences").split(" "));

    /** Returns null if the customer does not compare. */
    static CompareQuestion find(String question) {
        for (String sentence : question.strip().split("(?<=[.!?\\n])\\s+")) {
            boolean compares = COMPARES.matcher(sentence).find();
            if (compares || WHICH_IS_BETTER.matcher(sentence).find()) {
                return new CompareQuestion(question, findParts(sentence), findCount(sentence), compares);
            }
            if (WHICH_OF_THEM.matcher(sentence).find()) {
                return new CompareQuestion(question, List.of(), MAX_PRODUCTS, false);
            }
        }
        return null;
    }

    private static List<String> findParts(String sentence) {
        List<String> parts = Arrays.stream(BETWEEN_PRODUCTS.split(sentence.toLowerCase()))
                .map(CompareQuestion::clean)
                .filter(part -> !part.isEmpty())
                .distinct()
                .toList();
        return parts.stream().allMatch(LAST_PRODUCT::equals) ? List.of() : parts;
    }

    private static String clean(String part) {
        String name = Arrays.stream(AFTER_THE_NAME.matcher(part).replaceAll("").split("[^\\p{L}\\p{M}\\p{N}'&-]+"))
                .filter(word -> !word.isEmpty() && !OTHER_WORDS.contains(word))
                .collect(Collectors.joining(" "));
        return IT.matcher(name).matches() ? LAST_PRODUCT : name;
    }

    private static int findCount(String sentence) {
        Matcher count = COUNT.matcher(sentence);
        if (!count.find()) {
            return MAX_PRODUCTS;
        }
        return count.group(1) != null ? 2 : count.group(2) != null ? 3 : 4;
    }
}
