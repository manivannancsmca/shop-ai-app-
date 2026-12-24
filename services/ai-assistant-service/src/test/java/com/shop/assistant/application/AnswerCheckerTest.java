package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnswerCheckerTest {

    private static final List<Product> FOUND = List.of(new Product(1L, "Arulon Book 14", "A quiet laptop.",
            "Arulon", "Laptops", new BigDecimal("57990.0"), "INR", Map.of(), 10, 4.3, 12));

    private final AnswerChecker checker = new AnswerChecker();

    @Test
    void acceptsARealPriceInEveryForm() {
        assertTrue(check("It costs ₹57,990."));
        assertTrue(check("It costs Rs. 57990 and is in stock."));
        assertTrue(check("It costs 57,990.00 rupees."));
        assertTrue(check("It costs 57990 rupees."));
    }

    @Test
    void refusesAPriceThatIsNotReal() {
        assertFalse(check("It costs ₹49,990."));
        assertFalse(check("It costs 49,990."));
        assertFalse(check("It costs 49990 rupees."));
        assertFalse(check("It costs ₹57,990, and ₹52,000 with a discount."));
    }

    @Test
    void acceptsTheAmountOfTheCustomer() {
        assertTrue(check("It is under your limit of ₹60,000."));
    }

    @Test
    void otherNumbersAreNotPrices() {
        assertTrue(check("It has 16 GB, weighs 1.3 kg and shows 1920 x 1200 points."));
    }

    @Test
    void refusesInventedStars() {
        assertTrue(checker.hasOnlyRealRatings("It has 4.3 out of 5 stars from 12 reviews.", FOUND, "good laptop"));
        assertFalse(checker.hasOnlyRealRatings("It has 4.9 stars.", FOUND, "good laptop"));
        assertFalse(checker.hasOnlyRealRatings("It has 300 reviews.", FOUND, "good laptop"));
    }

    private boolean check(String answer) {
        return checker.hasOnlyRealPrices(answer, FOUND, "quiet laptop under 60000");
    }

    @Test
    void theNumbersOfAListAreNotFacts() {
        String rules = "Write the reason. You get an email.";

        assertTrue(checker.hasOnlyKnownNumbers("1. Write the reason.\n2. You get an email.", rules));
        assertFalse(checker.hasOnlyKnownNumbers("1. You get an email within 3 days.", rules));
    }
}
