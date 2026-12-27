package com.shop.assistant.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TopicWordsTest {

    @ParameterizedTest
    @CsvSource({
            "oders, orders", "Oders, Orders", "Custmer, Customer", "Costumer, Customer", "odrers, orders", "orderss, orders", "ordr, order",
            "custmers, customers", "custamers, customers", "costumers, customers",
            "paymnets, payments", "stok, stock", "slaes, sales", "coupens, coupons", "reveiws, reviews",
            "retuns, returns", "delivry, delivery", "yesturday, yesterday"})
    void correctsOneMistake(String typed, String right) {
        assertEquals(right, TopicWords.correct(typed));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Orders", "stick", "stack", "scales", "borders", "costume", "projects", "massage", "sock", "Ravi", "rice", "o"})
    void leavesOtherWords(String word) {
        assertEquals(word, TopicWords.correct(word));
    }
}
