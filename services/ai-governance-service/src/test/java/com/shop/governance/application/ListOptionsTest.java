package com.shop.governance.application;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListOptionsTest {

    @Test
    void bothDaysAreIncludedInTheTimeOfTheShop() {
        LocalDate day = LocalDate.of(2026, 12, 1);
        ListOptions options = new ListOptions(day, day, null, false);

        // Midnight in India is 18:30 of the day before in London
        assertEquals(Instant.parse("2026-11-30T18:30:00Z"), options.start());
        assertEquals(Instant.parse("2026-12-01T18:30:00Z"), options.end());
    }

    @Test
    void theOldestRowComesFirstOnlyIfTheAdminWantsIt() {
        assertFalse(ListOptions.NONE.isOldestFirst());
        assertFalse(new ListOptions(null, null, "occurredAt", true).isOldestFirst());
        assertTrue(new ListOptions(null, null, "occurredAt", false).isOldestFirst());
        assertThrows(ResponseStatusException.class, () -> new ListOptions(null, null, "tool", false).isOldestFirst());
    }
}
