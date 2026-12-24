package com.shop.rag.api;

import com.shop.rag.domain.DocumentVersion;

public record HelpDocumentSummary(Long id, String title) {

    public static HelpDocumentSummary from(DocumentVersion document) {
        return new HelpDocumentSummary(document.getDocumentId(), document.getTitle());
    }
}
