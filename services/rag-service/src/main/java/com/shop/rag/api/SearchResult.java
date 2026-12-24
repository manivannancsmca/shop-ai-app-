package com.shop.rag.api;

import com.shop.rag.domain.Chunk;

/** A part of a document, and where it comes from. */
public record SearchResult(Long documentId, int version, String title, String section, String text) {

    public static SearchResult from(Chunk chunk) {
        return new SearchResult(chunk.documentId(), chunk.version(), chunk.title(), chunk.section(), chunk.text());
    }
}
