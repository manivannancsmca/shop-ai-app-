package com.shop.commercemcp.application;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ArgumentHashTest {

    @Test
    void theOrderOfTheInputsDoesNotMatter() {
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("text", "milk");
        first.put("maxPrice", 200);
        Map<String, Object> second = new LinkedHashMap<>();
        second.put("maxPrice", 200);
        second.put("text", "milk");

        assertEquals(ArgumentHash.of(first), ArgumentHash.of(second));
    }

    @Test
    void otherInputsHaveAnotherHashAndNobodyCanReadThem() {
        String hash = ArgumentHash.of(Map.of("text", "milk"));

        assertNotEquals(hash, ArgumentHash.of(Map.of("text", "bread")));
        assertFalse(hash.contains("milk"));
        assertEquals(64, hash.length());
    }
}
