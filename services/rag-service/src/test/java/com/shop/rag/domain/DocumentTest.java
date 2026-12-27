package com.shop.rag.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentTest {

    private final Document document = new Document("Returns");

    @Test
    void customersKeepTheOldVersionUntilTheNewOneIsPublished() {
        document.publish(1);
        document.addVersion(1, "Returns and refunds");

        assertEquals(2, document.getLatestVersion());
        assertEquals(1, document.getPublishedVersion());

        document.publish(2);
        assertEquals(2, document.getPublishedVersion());
    }

    @Test
    void anUnpublishedDocumentIsNotForCustomers() {
        document.publish(1);
        document.unpublish(1);

        assertFalse(document.isPublished());
    }

    @Test
    void ifTheJobWasNotFinishedItMustLookAgainAfterUnpublish() {
        document.publish(1);
        document.unpublish(1);
        assertNotEquals(document.getPublishedVersion(), document.getIndexedVersion());

        document.markIndexed();
        assertEquals(document.getPublishedVersion(), document.getIndexedVersion());
    }

    @Test
    void anOldVersionIsRefused() {
        document.addVersion(1, "Returns");

        BusinessRuleException exception =
                assertThrows(BusinessRuleException.class, () -> document.addVersion(1, "Other title"));
        assertEquals("STALE_VERSION", exception.getCode());
    }
}
