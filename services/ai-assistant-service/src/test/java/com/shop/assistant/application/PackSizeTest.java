package com.shop.assistant.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PackSizeTest {

    @ParameterizedTest
    @CsvSource({"1 kg,1,kg", "500 g,0.5,kg", "250ml,0.25,L", "1.5 L,1.5,L", "12 pieces,12,piece", "1 piece,1,piece",
            "25 bags,25,bag"})
    void readsTheSize(String text, BigDecimal amount, String unit) {
        PackSize size = PackSize.find(text);

        assertEquals(unit, size.unit());
        assertEquals(0, amount.compareTo(size.amount()));
    }

    /** The width of a pan says nothing about how much you get. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"26 cm", "big", "", "0 kg", "2 x 500 g"})
    void otherTextsHaveNoSize(String text) {
        assertNull(PackSize.find(text));
    }
}
