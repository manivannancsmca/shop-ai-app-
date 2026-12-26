package com.shop.productcommand.application;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClosestWordTest {

    private static final List<String> NAMES = List.of(
            "Fresh Tomatoes", "Fresh Milk", "Lamb Mince", "Paneer", "Toilet Paper", "Basmati Rice", "GRO-1001");

    @Test
    void findsTheWordWithTheFewestMistakes() {
        assertEquals(Optional.of("tomatoes"), ClosestWord.find("Tomattoes", NAMES, List.of())); // one letter too many
        assertEquals(Optional.of("basmati"), ClosestWord.find("basmti", NAMES, List.of()));     // one letter is missing
        assertEquals(Optional.of("paneer"), ClosestWord.find("panner", NAMES, List.of()));      // a wrong letter
        assertEquals(Optional.of("milk"), ClosestWord.find("mlik", NAMES, List.of()));          // two letters are swapped
        assertEquals(Optional.of("tomatoes"), ClosestWord.find("tomatt", NAMES, List.of()));    // not finished, and wrong
    }

    @Test
    void theOtherWordsOfTheSearchMustFitToo() {
        List<String> names = List.of("Fresh Tomatoes", "Tomatillo Sauce");

        assertEquals(Optional.of("tomatoes"), ClosestWord.find("tomatte", names, List.of("Fresh")));
        assertEquals(Optional.of("tomatillo"), ClosestWord.find("tomatte", names, List.of("sauce")));
    }

    @Test
    void aWordThatIsTooDifferentIsNoResult() {
        assertEquals(Optional.empty(), ClosestWord.find("xyzzy", NAMES, List.of()));
        assertEquals(Optional.empty(), ClosestWord.find("silk", NAMES, List.of())); // the first letter must be right
        assertEquals(Optional.empty(), ClosestWord.find("ri", NAMES, List.of()));   // too short to say
    }

    @Test
    void aModelNumberMustBeExact() {
        assertEquals(Optional.empty(), ClosestWord.find("GRO-1002", NAMES, List.of()));
    }
}
