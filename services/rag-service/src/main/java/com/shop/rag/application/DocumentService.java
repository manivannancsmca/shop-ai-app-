package com.shop.rag.application;

import com.shop.rag.domain.Document;
import com.shop.rag.domain.DocumentVersion;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Saves the documents in MySQL. IndexJob brings the published ones to the search. */
@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;

    public DocumentService(DocumentRepository documentRepository, DocumentVersionRepository versionRepository) {
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
    }

    @Transactional
    public Document create(String title, String text) {
        Document document = documentRepository.save(new Document(title));
        versionRepository.save(new DocumentVersion(document, text));
        return document;
    }

    /** Customers do not see the new text before it is published. */
    @Transactional
    public Document change(Long id, int version, String title, String text) {
        Document document = getDocument(id);
        document.addVersion(version, title);
        versionRepository.save(new DocumentVersion(document, text));
        return document;
    }

    @Transactional
    public Document publish(Long id, int version) {
        Document document = getDocument(id);
        document.publish(version);
        return document;
    }

    @Transactional
    public Document unpublish(Long id, int version) {
        Document document = getDocument(id);
        document.unpublish(version);
        return document;
    }

    public Document getDocument(Long id) {
        return documentRepository.findById(id).orElseThrow(() -> notFound(id));
    }

    public String getLatestText(Document document) {
        return versionRepository.findByDocumentIdAndVersion(document.getId(), document.getLatestVersion()).getText();
    }

    public List<Document> listDocuments() {
        return documentRepository.findAll(Sort.by("title"));
    }

    // For customers: only published documents

    public List<DocumentVersion> listPublished() {
        return versionRepository.findPublished();
    }

    public DocumentVersion getPublished(Long id) {
        Document document = getDocument(id);
        if (!document.isPublished()) {
            throw notFound(id);
        }
        return versionRepository.findByDocumentIdAndVersion(id, document.getPublishedVersion());
    }

    private NotFoundException notFound(Long id) {
        return new NotFoundException("Document " + id + " was not found.");
    }
}
