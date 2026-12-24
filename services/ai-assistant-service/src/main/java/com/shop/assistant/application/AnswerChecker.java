package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A model can write a wrong price and sound very sure. So we do not trust it: every amount in the answer
 * must be a real price from our services, or an amount the customer wrote.
 */
@Component
public class AnswerChecker {

    /** Finds "₹57,990", "Rs. 57990", "INR 57990", "57,990" and "57990 rupees". */
    private static final Pattern AMOUNT = Pattern.compile(
            "(?:₹|\\bRs\\.?|\\bINR)\\s*(\\d[\\d,]*(?:\\.\\d+)?)"
                    + "|\\b(\\d{1,3}(?:,\\d{2,3})+(?:\\.\\d+)?)"
                    + "|\\b(\\d+(?:\\.\\d+)?)\\s*(?:rupees|INR)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Numbers of the customer, also without a currency: "under 60000". */
    private static final Pattern NUMBER = Pattern.compile("\\d[\\d,]*(?:\\.\\d+)?");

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
            if (!isPrice && !isInQuestion(amount, question)) {
                return false;
            }
        }
        return true;
    }

    private boolean isInQuestion(BigDecimal amount, String question) {
        return NUMBER.matcher(question).results()
                .anyMatch(number -> toNumber(number.group()).compareTo(amount) == 0);
    }

    private BigDecimal toNumber(String text) {
        return new BigDecimal(text.replace(",", ""));
    }
}
