package com.shop.assistant.application;

import com.shop.assistant.domain.Guardrail;
import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void findsTheNamesOfOurTools() {
        assertTrue(checker.talksAboutTools("I can call only one tool: \"findProducts\"."));
        assertTrue(checker.talksAboutTools("It looks like the tool result is empty, so I do not know it."));
        assertFalse(checker.talksAboutTools("I found two products for you."));
    }

    @Test
    void findsAnAnswerThatDoesNotHelp() {
        assertTrue(checker.isNoAnswer("I do not know that."));
        assertTrue(checker.isNoAnswer("Sorry, I don't know if it is open."));
        assertTrue(checker.isNoAnswer("Sorry, I don’t know."));
        assertFalse(checker.isNoAnswer("You can return it within 10 days."));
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

    @ParameterizedTest
    @ValueSource(strings = {"We have washing machines in Household Essentials. The Arulon Book 14 costs ₹57,990.",
            "Yes, we sell a washing machine. Look at the Arulon Book 14.",
            "We have a variety of washing machines, like the Arulon Book 14."})
    void findsAProductThatWeDoNotHave(String answer) {
        assertEquals(Guardrail.UNKNOWN_PRODUCT, checker.findProblem(answer, FOUND, "Do you have washing machines?"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"We do not have washing machines. But we have the Arulon Book 14.",
            "We don't currently have washing machines.", "We have no washing machines.",
            "We have the Arulon Book 14 for washing machines."})
    void anHonestNoIsFine(String answer) {
        assertNull(checker.findProblem(answer, FOUND, "Do you have washing machines?"));
    }

    @Test
    void anAnswerAboutWhatWeHaveIsFine() {
        assertNull(checker.findProblem("We have a laptop: the Arulon Book 14.", FOUND, "Do you have a laptop?"));
        assertNull(checker.findProblem("We have new products, like the Arulon Book 14.", FOUND, "Do you have new products?"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"We do not have the Arulon Book 14 in our shop.", "Sorry, we don't sell the Arulon Book 14.",
            "Our shop does not offer an arulon book 14.", "The Arulon Book 14 is not in our shop.",
            "The Arulon Book 14 isn’t available for purchase.", "We cannot find the Arulon Book 14."})
    void findsADeniedProduct(String answer) {
        assertEquals(FOUND, checker.findDenied(answer, FOUND));
    }

    @ParameterizedTest
    @ValueSource(strings = {"The Arulon Book 14 costs ₹57,990.", "The Arulon Book 14 does not have a touchscreen.",
            "We do not have a pink laptop, but the Arulon Book 14 is quiet.", "The Arulon Book 14 is not heavy.",
            "We do not have reviews for the Arulon Book 14.",
            "We do not have the Arulon Book 14 Pro."})
    void aNormalNoIsNotADeniedProduct(String answer) {
        assertEquals(List.of(), checker.findDenied(answer, FOUND));
    }

    @Test
    void aSoldOutProductCanBeNotAvailable() {
        Product soldOut = new Product(1L, "Arulon Book 14", "A quiet laptop.",
                "Arulon", "Laptops", new BigDecimal("57990.0"), "INR", Map.of(), 0, 4.3, 12);

        assertEquals(List.of(), checker.findDenied("The Arulon Book 14 is not available now.", List.of(soldOut)));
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
