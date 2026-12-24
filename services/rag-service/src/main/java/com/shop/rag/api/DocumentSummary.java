package com.shop.rag.api;

import com.shop.rag.domain.Document;

import java.util.Objects;

/**
 * For the admin area. publishedVersion is null if customers cannot read the document.
 * inSearch says if IndexJob has finished its work.
 */
public record DocumentSummary(Long id, String title, int version, Integer publishedVersion, boolean inSearch) {

    public static DocumentSummary from(Document document) {
        return new DocumentSummary(document.getId(), document.getTitle(), document.getLatestVersion(),
                document.getPublishedVersion(),
                Objects.equals(document.getPublishedVersion(), document.getIndexedVersion()));
    }
}
