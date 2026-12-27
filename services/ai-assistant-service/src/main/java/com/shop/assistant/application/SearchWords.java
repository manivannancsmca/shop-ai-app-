package com.shop.assistant.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Finds what the admin is looking for: "How many bananas do we have?" -> "banana".
 * We cannot know all products and customers here. So we know the normal words (admin/common-words.txt), and take the rest.
 */
@Component
public class SearchWords {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}.@+&_'-]*");
    /** Not a part of an email address, or of a code like "KD-12". */
    private static final Pattern ONLY_LETTERS = Pattern.compile("(?<![\\p{N}.@+_-])\\b\\p{L}++(?![\\p{N}@+_-])");
    /** "test customer" can be a full name, but not "Ravi's customer account". */
    private static final Pattern NAME_WITH_CUSTOMER = Pattern.compile(
            "(?<![\\p{L}.@]|\\p{L}')([\\p{L}-]+) (customer)\\b", Pattern.CASE_INSENSITIVE);
    private static final int MAX_WORDS = 4;
    /** A category, but also a normal word. Only the product list can search a category. */
    private static final String VEGETABLES = "vegetables";

    private final Set<String> commonWords;

    public SearchWords(@Value("classpath:admin/common-words.txt") Resource file) throws IOException {
        commonWords = new HashSet<>(List.of(file.getContentAsString(StandardCharsets.UTF_8).split("\\s+")));
    }

    /** "How many oders today?" -> "How many orders today?" Else we would search for a customer with the name "oder". */
    public String correctTopics(String question) {
        return ONLY_LETTERS.matcher(question).replaceAll(word -> isCommon(word.group()) ? word.group() : TopicWords.correct(word.group()));
    }

    /**
     * Returns an empty text if there is nothing to search.
     *
     * @param withCategories true if the list can search a category too: "Which vegetables are below 40 rupees?"
     */
    public String find(String question, boolean withCategories) {
        String text = question.replace('’', '\'');
        int customerInName = findCustomerInName(text);
        return WORD.matcher(text).results()
                .filter(match -> match.start() == customerInName || isSearchWord(clean(match.group()), withCategories))
                .map(match -> clean(match.group()))
                .limit(MAX_WORDS)
                .map(SearchWords::removePlural)
                .collect(Collectors.joining(" "));
    }

    /**
     * The place of the word "customer" in the question, if it can be a part of a name. Else -1.
     * "ravi customer" can also mean the customer Ravi. The website knows the customers, so it decides (ShopAnswer.jsx).
     */
    private int findCustomerInName(String text) {
        Matcher name = NAME_WITH_CUSTOMER.matcher(text);
        while (name.find()) {
            if (!isCommon(name.group(1))) { // not "the customer"
                return name.start(2);
            }
        }
        return -1;
    }

    /** "Ravi's" -> "Ravi" */
    private static String clean(String word) {
        return word.replaceAll("[.'-]+$|'s$", "");
    }

    private boolean isSearchWord(String word, boolean withCategories) {
        return !isCommon(word) || withCategories && word.equalsIgnoreCase(VEGETABLES);
    }

    private boolean isCommon(String word) {
        return commonWords.contains(word.toLowerCase(Locale.ROOT)) || PriceFinder.RUPEES.matcher(word).matches()
                || word.matches("\\d{1,3}(st|nd|rd|th)?|20\\d{2}");
    }

    /**
     * The lists find a part of a name, so "banana" finds "Bananas", but not the other way round.
     * A word with a big letter is often a name, and "James" must stay "James".
     */
    private static String removePlural(String word) {
        if (word.length() < 4 || !word.equals(word.toLowerCase(Locale.ROOT)) || word.contains("@")) return word;
        if (word.endsWith("ies")) return word.substring(0, word.length() - 3); // "berries" -> "berr"
        if (word.endsWith("oes")) return word.substring(0, word.length() - 2); // "mangoes" -> "mango"
        if (word.endsWith("s") && !word.endsWith("ss")) return word.substring(0, word.length() - 1);
        return word;
    }
}
