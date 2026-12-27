package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ProductWordsTest {

    @ParameterizedTest
    @CsvSource({
            "Dark Chocolate, do you have choclate?, true",  // one letter is missing
            "Dark Chocolate, do you have chocolade?, true", // one letter is wrong
            "Dark Chocolate, do you have chocolates?, true",
            "Dark Chocolate, do you have choclade?, false", // two mistakes
            "Butter, which one is better?, false",          // short words must be the same
            "Whole Sea Fish, do you sell fish?, true"})
    void findsAWordOfTheName(String name, String question, boolean expected) {
        assertEquals(expected, ProductWords.hasWordOf(product(name, ""), question));
    }

    @ParameterizedTest
    @CsvSource({
            "Basmati Rice, rice, true",
            "Basmati Rice, red rice, false",       // we do not know if it is red
            "Farm Fresh Eggs, egg, true",
            "Eggless Mayonnaise, egg, false",
            "Green Tea, green tea, true",
            "Frozen Green Peas, green tea, false",
            "Dark Chocolate, choclate, true",
            "Festival Sweets Gift Box, gift cards, false"})
    void findsAllWordsInTheName(String name, String words, boolean expected) {
        assertEquals(expected, ProductWords.hasAllWords(product(name, ""), words));
    }

    @ParameterizedTest
    @CsvSource({
            "I need something to wash my clothes, true",
            "I need something good, false",
            "I need a new phone, false"})
    void findsAWordOfTheDescription(String question, boolean expected) {
        Product liquid = product("Laundry Liquid", "Good liquid for the washing machine.");

        assertEquals(expected, ProductWords.isDescribedBy(liquid, question));
    }

    @ParameterizedTest
    @CsvSource({
            "Assam Tea, teas, true",
            "Alphonso Mangoes, mango, true",
            "Rice Flour, rice, false"})
    void theLastWordSaysWhatItIs(String name, String words, boolean expected) {
        assertEquals(expected, ProductWords.endsWith(name, words));
    }

    @ParameterizedTest
    @CsvSource({
            "Yogurt Cup, yogurt, true",
            "Steel Water Bottle, water, false"})
    void aWordInTheMiddleSaysLittle(String name, String words, boolean expected) {
        assertEquals(expected, ProductWords.startsOrEndsWithWordOf(name, words));
    }

    @Test
    void withoutWordsNothingFits() {
        assertFalse(ProductWords.hasAllWords("Assam Tea", " ?"));
    }

    private static Product product(String name, String description) {
        return new Product(1L, name, description, "Brand", "Pantry & Staples", new BigDecimal("100"), "INR",
                Map.of(), 10, 4.3, 12);
    }
}
