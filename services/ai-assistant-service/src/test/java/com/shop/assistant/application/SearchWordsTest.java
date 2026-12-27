package com.shop.assistant.application;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SearchWordsTest {

    private final SearchWords searchWords = new SearchWords(new ClassPathResource("admin/common-words.txt"));

    SearchWordsTest() throws IOException {
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "How many bananas do we have?              | banana",
            "Do we sell mangoes?                       | mango",
            "What does the Basmati Rice cost?          | Basmati Rice",
            "Has Ravi's order arrived?                 | Ravi",
            "Show me the customer James Miller         | James Miller",
            "Show the orders of Test Customer          | Test Customer",
            "Has Test Customer's order arrived?        | Test Customer",
            "The Customer Test Customer                | Test Customer",
            "Show me the Customer James Miller         | James Miller",
            "Show Ravi Customer Orders                 | Ravi Customer",
            "Is Ravi's Customer account blocked?       | Ravi",
            "test customer                             | test customer",
            "is the customer 'test customer' blocked?  | test customer",
            "has test customer bought rice?            | test customer rice",
            "Which customer bought rice?               | rice",
            "Is ravi@example.com customer?             | ravi@example.com",
            "Show the test customers                   | test",
            "find ravi@example.com                     | ravi@example.com",
            "How often was WELCOME10 used?             | WELCOME10",
            "What is the price of milk in ruppes?      | milk",
            "Which orders did we get in the last 7 days? | ''",
            "products in the price range of milk       | milk",
            "Which products are low in stock?          | ''"})
    void takesTheWordsThatAreNotNormal(String question, String words) {
        assertEquals(words, searchWords.find(question, false));
    }

    @Test
    void onlyTheProductListFindsVegetables() {
        assertEquals("vegetable", searchWords.find("Which vegetables do we have?", true));
        assertEquals("", searchWords.find("Which vegetables do we have?", false));
    }
}
