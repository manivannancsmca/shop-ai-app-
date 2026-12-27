package com.shop.inventory.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StockItemTest {

    @Test
    void reserveMovesItemsFromAvailableToReserved() {
        StockItem item = itemWithStock(5);

        item.reserve(2);

        assertEquals(3, item.getAvailable());
        assertEquals(2, item.getReserved());
    }

    @Test
    void cannotReserveMoreThanAvailable() {
        StockItem item = itemWithStock(1);

        assertThrows(BusinessRuleException.class, () -> item.reserve(2));
        assertEquals(1, item.getAvailable());
    }

    @Test
    void releasePutsItemsBack() {
        StockItem item = itemWithStock(5);
        item.reserve(2);

        item.release(2);

        assertEquals(5, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void aRetiredProductKeepsItsPieces() {
        StockItem item = itemWithStock(5);

        item.update("Arulon Book 14", 2, false);

        assertFalse(item.isSold());
        assertEquals(5, item.getAvailable());
    }

    @Test
    void anOldEventDoesNotBringARetiredProductBack() {
        StockItem item = itemWithStock(5);
        item.update("New name", 3, false);

        item.update("Old name", 2, true);

        assertFalse(item.isSold());
        assertEquals("New name", item.getName());
    }

    /** After the update to phase 70 we read all events again. The last one has a version that we already know. */
    @Test
    void theSameVersionAgainFillsTheNewColumn() {
        StockItem item = itemWithStock(5); // version 1

        item.update("Arulon Book 14", 1, false);

        assertFalse(item.isSold());
    }

    @Test
    void adminCannotRemoveMoreThanAvailable() {
        assertThrows(BusinessRuleException.class, () -> itemWithStock(3).adjust(-4));
    }

    private StockItem itemWithStock(int quantity) {
        StockItem item = new StockItem(1L, "LAP-1042", "Arulon Book 14", 1);
        item.adjust(quantity);
        return item;
    }
}
