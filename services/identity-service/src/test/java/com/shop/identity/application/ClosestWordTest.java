package com.shop.identity.application;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClosestWordTest {

    private static final List<String> NAMES = List.of("Milan Piran", "Priya Sharma", "Peter Miller", "José Álvarez");

    @Test
    void findsANameWithATypingMistake() {
        assertEquals(Optional.of("priya"), ClosestWord.find("Pirya", NAMES, List.of()));
        assertEquals(Optional.of("sharma"), ClosestWord.find("sharmaa", NAMES, List.of()));
        assertEquals(Optional.of("miller"), ClosestWord.find("mller", NAMES, List.of()));
        assertEquals(Optional.of("alvarez"), ClosestWord.find("alvarz", NAMES, List.of()));
    }

    @Test
    void anotherNameIsNoTypingMistake() {
        assertEquals(Optional.empty(), ClosestWord.find("Paul", NAMES, List.of()));
        assertEquals(Optional.empty(), ClosestWord.find("pirya@example.com", NAMES, List.of())); // an email must be exact
    }
}
