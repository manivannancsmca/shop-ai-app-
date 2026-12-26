package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminFilterTest {

    @Test
    void aWordOfTheTitleFindsTheKindsOfAlerts() {
        assertEquals(List.of(AlertKind.STUCK_ORDERS), AdminFilter.findKinds("STUCK"));
        assertEquals(List.of(AlertKind.AI_MONEY_50, AlertKind.AI_MONEY_80, AlertKind.AI_MONEY_100),
                AdminFilter.findKinds("money"));
        assertEquals(List.of(), AdminFilter.findKinds("milk"));
    }

    @Test
    void theTextIsSplitAndSpecialLettersAreNormalLetters() {
        assertEquals(List.of("late", "milk"), AdminFilter.splitWords("  late   milk "));
        assertEquals(List.of(), AdminFilter.splitWords(" "));
        assertEquals("100!%!_!!", AdminFilter.escape("100%_!"));
    }
}
