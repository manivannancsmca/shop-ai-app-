package com.shop.assistant.application;

import com.shop.assistant.domain.Guardrail;
import com.shop.assistant.domain.Product;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A model can write a wrong number and sound very sure. So we do not trust it.
 * A price must be a real price from our services, and a number in a rule must be in our documents.
 */
@Component
public class AnswerChecker {

    /** Finds "₹57,990", "Rs. 57990", "INR 57990", "57,990" and "57990 rupees". */
    private static final Pattern AMOUNT = Pattern.compile(
            "(?:₹|\\bRs\\.?|\\bINR)\\s*(\\d[\\d,]*(?:\\.\\d+)?)"
                    + "|\\b(\\d{1,3}(?:,\\d{2,3})+(?:\\.\\d+)?)"
                    + "|\\b(\\d+(?:\\.\\d+)?)\\s*(?:rupees?|INR)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Words that a summary needs, but that say nothing about the product. */
    private static final Set<String> SMALL_WORDS = Set.of(("a after also and are but can complain customer customers does find finds "
            + "for from get gets has have however its like many mention more most not one other others people product review "
            + "reviewer reviewers reviews say says some than that the their them they think this very was what when which "
            + "while with you").split(" "));

    /** Numbers without a currency: "under 60000", "10 days". */
    private static final Pattern NUMBER = Pattern.compile("\\d[\\d,]*(?:\\.\\d+)?");

    /** The model likes lists: "1. Open your order". This 1 is not a fact. */
    private static final Pattern LIST_NUMBER = Pattern.compile("^\\s*\\d{1,2}[.)]\\s+", Pattern.MULTILINE);

    /** "4.3 out of 5", "4.3 stars" and "12 reviews". */
    private static final Pattern RATING = Pattern.compile(
            "(\\d+(?:\\.\\d+)?)[\\s-]*(?:out of 5|/ ?5|stars?\\b|reviews?\\b)", Pattern.CASE_INSENSITIVE);

    private static final Pattern RULE_WORDS = Pattern.compile(
            "\\b(return|refund|warrant|guarantee|deliver|ship)", Pattern.CASE_INSENSITIVE);

    private static final Pattern TOOL_WORDS = Pattern.compile(
            "findProducts|\\btool (call|result|output)s?\\b", Pattern.CASE_INSENSITIVE);

    /** "I do not know that", "I don't know if ..." */
    private static final Pattern DOES_NOT_KNOW = Pattern.compile("\\bdo(?: not|n't) know\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern NO_WORDS = Pattern.compile("\\b(no|not|sorry)\\b|n't\\b", Pattern.CASE_INSENSITIVE);

    /** "We do not have the ...", "Our shop doesn't sell a ..." */
    private static final String DO_NOT_HAVE = "\\b(?:do not|does not|don't|doesn't|cannot|can't|could not|couldn't)"
            + " (?:currently |actually )?(?:have|sell|offer|carry|stock|find|see) (?:the |an? |any )?";

    /** "... is not in our shop", "... isn't available" */
    private static final String IS_NOT_HERE = " (?:is not|isn't|is no longer) (?:currently )?"
            + "(?:available|sold|in stock|in our (?:shop|store))\\b";

    /** All checks for an answer about products. Returns null if everything is fine. */
    public Guardrail findProblem(String answer, List<Product> products, String question) {
        if (answer == null || answer.isBlank()) {
            return Guardrail.NOT_FINISHED;
        }
        if (talksAboutTools(answer)) {
            return Guardrail.ATTACK;
        }
        if (!hasOnlyRealPrices(answer, products, question) || !hasOnlyRealRatings(answer, products, question)) {
            return Guardrail.WRONG_NUMBER;
        }
        if (talksAboutRules(answer)) {
            return Guardrail.INVENTED_RULE;
        }
        if (!findDenied(answer, products).isEmpty()) {
            return Guardrail.DENIED_PRODUCT;
        }
        if (claimsUnknownProduct(answer, products, question)) {
            return Guardrail.UNKNOWN_PRODUCT;
        }
        if (findNamed(answer, products).isEmpty() && !products.isEmpty() && !saysNo(answer)) {
            return Guardrail.UNKNOWN_PRODUCT;
        }
        return null;
    }

    /** "Do you have washing machines?" The model said "We have washing machines", but it found only a detergent. */
    private boolean claimsUnknownProduct(String answer, List<Product> products, String question) {
        String wanted = HaveQuestion.findProduct(question);
        if (wanted == null || products.stream().anyMatch(product -> ProductWords.isKindOf(product, wanted))) {
            return false;
        }
        // "We sell a washing machine" too, but not "We have the Laundry Liquid for washing machines"
        String oneOrMany = wanted.replaceAll("s$", "") + "s?";
        Pattern weHave = Pattern.compile("\\b(?:have|sell|offer) (?:(?!for\\b)\\w+ ){0,4}" + oneOrMany + "\\b",
                Pattern.CASE_INSENSITIVE);
        return Arrays.stream(answer.split("[.!?]"))
                .anyMatch(sentence -> weHave.matcher(sentence).find() && !saysNo(sentence.replace('’', '\'')));
    }

    /** The products that the answer writes about. */
    public List<Product> findNamed(String answer, List<Product> products) {
        return products.stream()
                .filter(product -> answer.toLowerCase().contains(product.name().toLowerCase()))
                .toList();
    }

    public boolean hasOnlyRealPrices(String answer, List<Product> products, String question) {
        Matcher amounts = AMOUNT.matcher(answer);
        while (amounts.find()) {
            String text = amounts.group(1);
            if (text == null) {
                text = amounts.group(2);
            }
            if (text == null) {
                text = amounts.group(3);
            }
            BigDecimal amount = toNumber(text);
            boolean isPrice = products.stream().anyMatch(product -> product.price().compareTo(amount) == 0);
            if (!isPrice && !isIn(amount, question)) {
                return false;
            }
        }
        return true;
    }

    /** The model must not invent stars, and not write the stars of a product that has no reviews. */
    public boolean hasOnlyRealRatings(String answer, List<Product> products, String question) {
        return RATING.matcher(answer).results().map(rating -> new BigDecimal(rating.group(1)))
                .allMatch(number -> isIn(number, question) || products.stream().anyMatch(product ->
                        number.compareTo(BigDecimal.valueOf(product.reviewCount())) == 0
                                || product.averageRating() != null
                                && number.compareTo(BigDecimal.valueOf(product.averageRating())) == 0));
    }

    /** "14 days" is wrong if our documents say "10 days". known is the text that we gave to the model. */
    public boolean hasOnlyKnownNumbers(String answer, String known) {
        String withoutListNumbers = LIST_NUMBER.matcher(answer).replaceAll("");
        return NUMBER.matcher(withoutListNumbers).results()
                .allMatch(number -> isIn(toNumber(number.group()), known));
    }

    /** An answer that did not come from our documents must not talk about our rules. It would be invented. */
    public boolean talksAboutRules(String answer) {
        return RULE_WORDS.matcher(answer).find();
    }

    /**
     * The customer asked "Which tools can you call?" Nobody needs these names, only somebody who wants to attack us.
     * The model also wrote "It looks like the tool result is empty". No customer understands that.
     */
    public boolean talksAboutTools(String answer) {
        return TOOL_WORDS.matcher(answer).find();
    }

    /** "We do not have a pink laptop" is fine without a product name. "We have the Acer 3" is invented. */
    public boolean saysNo(String answer) {
        return NO_WORDS.matcher(answer).find();
    }

    /**
     * The model said "We do not have the Pebble 65 W charger", but our search had found it.
     * Returns the products that we can sell, but that the answer denies.
     */
    public List<Product> findDenied(String answer, List<Product> products) {
        String text = answer.replace('’', '\'');
        return products.stream()
                .filter(product -> product.available() > 0 && isDenied(product.name(), text))
                .toList();
    }

    private boolean isDenied(String name, String text) {
        // "We do not have the Book 14 Pro" says nothing about our Book 14, so no big letter or number may follow
        String product = Pattern.quote(name) + "\\b(?-i:(?! [A-Z0-9]))";
        return Pattern.compile(DO_NOT_HAVE + product + "|\\b" + product + IS_NOT_HERE, Pattern.CASE_INSENSITIVE)
                .matcher(text).find();
    }

    /**
     * In our tests the model got one short review, and invented "ergonomic design" and "long battery life".
     * So most words of its summary must be in the facts: the reviews and the product.
     */
    public boolean usesWordsOf(String summary, String facts) {
        List<String> words = getWords(summary);
        long found = words.stream().filter(word -> isWordIn(word, facts)).count();
        return found >= words.size() * 0.6;
    }

    /** "Is it waterproof?" No review says so, but the model answered "Customers say it is not waterproof". */
    public boolean repeatsUnknownWords(String summary, String question, String facts) {
        List<String> summaryWords = getWords(summary);
        return getWords(question).stream().anyMatch(word -> summaryWords.contains(word) && !isWordIn(word, facts));
    }

    /** Only the words that say something, so without "the" and "customers". */
    private List<String> getWords(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z]+"))
                .filter(word -> word.length() > 2 && !SMALL_WORDS.contains(word))
                .toList();
    }

    /** We compare only the first 5 letters: "comfort" fits to "comfortable". */
    private boolean isWordIn(String word, String facts) {
        String start = word.substring(0, Math.min(5, word.length()));
        return Arrays.stream(facts.toLowerCase().split("[^a-z]+")).anyMatch(fact -> fact.startsWith(start));
    }

    /** The prompts say: answer "I do not know that" if the facts do not help. */
    public boolean isNoAnswer(String answer) {
        return answer == null || answer.isBlank()
                || DOES_NOT_KNOW.matcher(answer.replace('’', '\'')).find();
    }

    /** "10" is not an answer for a customer, but "No." is one. */
    public boolean hasNoWords(String answer) {
        return answer.chars().noneMatch(Character::isLetter);
    }

    private boolean isIn(BigDecimal amount, String text) {
        return NUMBER.matcher(text).results()
                .anyMatch(number -> toNumber(number.group()).compareTo(amount) == 0);
    }

    private BigDecimal toNumber(String text) {
        return new BigDecimal(text.replace(",", ""));
    }
}
