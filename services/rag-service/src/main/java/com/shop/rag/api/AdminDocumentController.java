package com.shop.rag.api;

import com.shop.rag.application.DocumentService;
import com.shop.rag.domain.Document;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Admin API. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/knowledge/documents")
public class AdminDocumentController {

    private final DocumentService documentService;

    public AdminDocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public List<DocumentSummary> list() {
        return documentService.listDocuments().stream().map(DocumentSummary::from).toList();
    }

    @GetMapping("/{id}")
    public AdminDocumentResponse get(@PathVariable Long id) {
        Document document = documentService.getDocument(id);
        return new AdminDocumentResponse(DocumentSummary.from(document), documentService.getLatestText(document));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentSummary create(@Valid @RequestBody DocumentRequest request) {
        return DocumentSummary.from(documentService.create(request.title(), request.text()));
    }

    @PutMapping("/{id}")
    public DocumentSummary change(@PathVariable Long id, @Valid @RequestBody ChangeDocumentRequest request) {
        return DocumentSummary.from(
                documentService.change(id, request.version(), request.title(), request.text()));
    }

    @PostMapping("/{id}/publish")
    public DocumentSummary publish(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return DocumentSummary.from(documentService.publish(id, request.version()));
    }

    @PostMapping("/{id}/unpublish")
    public DocumentSummary unpublish(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return DocumentSummary.from(documentService.unpublish(id, request.version()));
    }
}
