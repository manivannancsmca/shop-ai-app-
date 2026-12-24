package com.shop.rag.api;

import com.shop.rag.application.DocumentService;
import com.shop.rag.application.SearchService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Everybody can read published documents, also without login. */
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final DocumentService documentService;
    private final SearchService searchService;

    public KnowledgeController(DocumentService documentService, SearchService searchService) {
        this.documentService = documentService;
        this.searchService = searchService;
    }

    @GetMapping("/documents")
    public List<HelpDocumentSummary> list() {
        return documentService.listPublished().stream().map(HelpDocumentSummary::from).toList();
    }

    @GetMapping("/documents/{id}")
    public HelpDocumentResponse get(@PathVariable Long id) {
        return HelpDocumentResponse.from(documentService.getPublished(id));
    }

    /** Finds the parts that can answer a question. ai-assistant-service uses it too. */
    @GetMapping("/search")
    public List<SearchResult> search(@RequestParam @NotBlank @Size(max = 1000) String q) {
        return searchService.search(q).stream().map(SearchResult::from).toList();
    }
}
