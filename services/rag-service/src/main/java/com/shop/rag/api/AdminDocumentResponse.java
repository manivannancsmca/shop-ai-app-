package com.shop.rag.api;

/** For the edit page: with the newest text, also if it is not published. */
public record AdminDocumentResponse(DocumentSummary document, String text) {
}
