package com.shop.rag.api;

import com.shop.rag.application.TextSplitter;
import com.shop.rag.domain.DocumentVersion;
import com.shop.rag.domain.Section;

import java.util.List;

public record HelpDocumentResponse(Long id, String title, int version, List<Section> sections) {

    public static HelpDocumentResponse from(DocumentVersion document) {
        return new HelpDocumentResponse(document.getDocumentId(), document.getTitle(), document.getVersion(),
                TextSplitter.splitIntoSections(document.getText()));
    }
}
