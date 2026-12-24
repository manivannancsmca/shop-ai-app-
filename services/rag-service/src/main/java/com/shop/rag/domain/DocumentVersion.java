package com.shop.rag.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One saved text of a document. It never changes. */
@Entity
@Table(name = "document_versions")
public class DocumentVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long documentId;
    private int version;
    private String title;

    @Column(columnDefinition = "mediumtext")
    private String text;

    private Instant createdAt;

    protected DocumentVersion() {
        // JPA needs an empty constructor
    }

    public DocumentVersion(Document document, String text) {
        this.documentId = document.getId();
        this.version = document.getLatestVersion();
        this.title = document.getTitle();
        this.text = text;
        this.createdAt = Instant.now();
    }

    public Long getDocumentId() {
        return documentId;
    }

    public int getVersion() {
        return version;
    }

    public String getTitle() {
        return title;
    }

    public String getText() {
        return text;
    }
}
