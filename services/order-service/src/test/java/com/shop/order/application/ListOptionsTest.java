package com.shop.order.application;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListOptionsTest {

    private static final Sort USUAL = Sort.by("id").descending();

    @Test
    void bothDaysAreIncludedInTheTimeOfTheShop() {
        ListOptions options = new ListOptions(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), null, false, null, null);

        // Midnight in India is 18:30 of the day before in London
        assertEquals(Instant.parse("2026-11-30T18:30:00Z"), options.start());
        assertEquals(Instant.parse("2026-12-02T18:30:00Z"), options.end());
        assertTrue(options.contains(options.start()));
        assertTrue(options.contains(Instant.parse("2026-12-02T18:29:59Z")));
        assertFalse(options.contains(options.end()));
        assertFalse(options.contains(options.start().minusMillis(1)));
    }

    @Test
    void withoutDaysEveryTimeIsIncluded() {
        assertNull(ListOptions.NONE.start());
        assertNull(ListOptions.NONE.end());
        assertTrue(ListOptions.NONE.contains(Instant.EPOCH));
    }

    @Test
    void sortsByAnAllowedColumnAndThenByTheId() {
        assertEquals(USUAL, ListOptions.NONE.toSort(USUAL, "id", "total"));
        assertEquals(Sort.by("total", "id").descending(), sortBy("total", true).toSort(USUAL, "id", "total", "status"));
        assertEquals(Sort.by("status", "id"), sortBy("status", false).toSort(USUAL, "id", "total", "status"));
        assertThrows(ResponseStatusException.class, () -> sortBy("customerId", false).toSort(USUAL, "id", "total"));
    }

    @Test
    void bothPricesAreIncluded() {
        ListOptions options = new ListOptions(null, null, null, false, new BigDecimal("100"), new BigDecimal("149.99"));

        assertTrue(options.containsPrice(new BigDecimal("100.00")));
        assertTrue(options.containsPrice(new BigDecimal("149.9900")));
        assertFalse(options.containsPrice(new BigDecimal("99.99")));
        assertFalse(options.containsPrice(new BigDecimal("150")));
        assertTrue(ListOptions.NONE.containsPrice(BigDecimal.ZERO));
    }

    private static ListOptions sortBy(String column, boolean desc) {
        return new ListOptions(null, null, column, desc, null, null);
    }
}
