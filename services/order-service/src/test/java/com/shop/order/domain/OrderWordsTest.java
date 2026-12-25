package com.shop.order.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderWordsTest {

    @Test
    void everyWordGetsItsMark() {
        assertEquals("w_om w_kumar w_9876543210 w_lap w_1042",
                OrderWords.toSearchText(List.of("Om Kumar", "9876543210", "LAP-1042")));
    }

    @Test
    void theCommandsOfTheFullTextIndexAreRemoved() {
        assertEquals(List.of("w_ravi", "w_x"), OrderWords.split("-ravi* \"~>(x)@"));
        assertEquals(List.of(), OrderWords.split(" -*+ "));
    }
}
