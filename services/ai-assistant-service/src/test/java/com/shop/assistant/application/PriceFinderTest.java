package com.shop.assistant.application;

import com.shop.assistant.application.PriceFinder.Price;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PriceFinderTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "how many product below 150 ruppes ?            |        | 149.99",
            "products under ₹150                            |        | 149.99",
            "products less than Rs. 1,500                   |        | 1499.99",
            "Which products are cheaper than 99.50 rupees?  |        | 99.49",
            "What costs less than 2k?                       |        | 1999.99",
            "products up to 150 rs                          |        | 150",
            "not more than 150 rupees                       |        | 150",
            "150 rupees or less                             |        | 150",
            "products above 500 rupess                      | 500.01 |",
            "Which items cost more than 500?                | 500.01 |",
            "at least 500 rupees                            | 500    |",
            "products between 100 and 200                   | 100    | 200",
            "products from 100 to 200 rupees                | 100    | 200",
            "100-200 rupees                                 | 100    | 200",
            "products between 200 and 100 rupees            | 100    | 200",
            "products above 100 but below 200 rupees        | 100.01 | 199.99",
            "products that cost 150 rupees                  | 150    | 150",
            "products below 100 or above 500                |        | 99.99"}) // together nothing: the first one counts
    void findsTheLimits(String question, BigDecimal min, BigDecimal max) {
        Price price = PriceFinder.find(question, false);

        assertEquals(min, price.min());
        assertEquals(max, price.max());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "How many products are below 5 in stock?",
            "Which products have less than 10 pieces?",
            "Which products have less than 10 left?",
            "products with less than 3 stars",
            "Is there rice under 5 kg?",
            "Which products did we sell more than 10 times?",
            "Which products are more than 30 days old?",
            "Did we get more than 100 orders?",
            "Show the orders of the last 7 days",
            "orders between 1 and 5 december",
            "Which customers registered before 2026?",
            "How much rice do we have?"})
    void otherNumbersAreNoPrice(String question) {
        assertNull(PriceFinder.find(question, false));
    }

    @Test
    void aShortQuestionNeedsTheTopic() {
        assertNull(PriceFinder.find("And below 100?", false));
        assertEquals(new BigDecimal("99.99"), PriceFinder.find("And below 100?", true).max());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "What is the cheapest rice?            | CHEAPEST       | What is the rice?",
            "Which product has the lowest price?   | CHEAPEST       | Which product has the ?",
            "most expensive products               | MOST_EXPENSIVE | products",
            "Which product has the highest price?  | MOST_EXPENSIVE | Which product has the ?"})
    void findsTheOrder(String question, String order, String rest) {
        Price price = PriceFinder.find(question, false);

        assertEquals(order, price.order());
        assertEquals(rest, price.rest());
    }

    @Test
    void theRestIsForTheSearch() {
        assertEquals("rice in the shop", PriceFinder.find("rice below 150 rupees in the shop", false).rest());
    }
}
