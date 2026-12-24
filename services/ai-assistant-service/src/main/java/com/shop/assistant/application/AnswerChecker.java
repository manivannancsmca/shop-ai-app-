package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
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
                    + "|\\b(\\d+(?:\\.\\d+)?)\\s*(?:rupees|INR)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Numbers without a currency: "under 60000", "10 days". */
    private static final Pattern NUMBER = Pattern.compile("\\d[\\d,]*(?:\\.\\d+)?");

    private static final Pattern RULE_WORDS = Pattern.compile(
            "\\b(return|refund|warrant|guarantee|deliver|ship)", Pattern.CASE_INSENSITIVE);

    private static final Pattern NO_WORDS = Pattern.compile("\\b(no|not|sorry)\\b|n't\\b", Pattern.CASE_INSENSITIVE);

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

    /** "14 days" is wrong if our documents say "10 days". known is the text that we gave to the model. */
    public boolean hasOnlyKnownNumbers(String answer, String known) {
        return NUMBER.matcher(answer).results()
                .allMatch(number -> isIn(toNumber(number.group()), known));
    }

    /** An answer that did not come from our documents must not talk about our rules. It would be invented. */
    public boolean talksAboutRules(String answer) {
        return RULE_WORDS.matcher(answer).find();
    }

    /** "We do not have a pink laptop" is fine without a product name. "We have the Acer 3" is invented. */
    public boolean saysNo(String answer) {
        return NO_WORDS.matcher(answer).find();
    }

    private boolean isIn(BigDecimal amount, String text) {
        return NUMBER.matcher(text).results()
                .anyMatch(number -> toNumber(number.group()).compareTo(amount) == 0);
    }

    private BigDecimal toNumber(String text) {
        return new BigDecimal(text.replace(",", ""));
    }
}
