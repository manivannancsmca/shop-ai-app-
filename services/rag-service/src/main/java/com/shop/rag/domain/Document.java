package com.shop.rag.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * A help document, for example "Returns". The texts are in DocumentVersion.
 * An admin can write a new version, while customers still read the published one.
 */
@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private int latestVersion;

    /** The version that customers can read, or null. */
    private Integer publishedVersion;

    /**
     * The version that is in the search. null = this document is not in the search, and that is right.
     * 0 = IndexJob has to look at it. An admin can unpublish a document while the job is still bringing it to the search.
     * With null, the job would then think that there is nothing to do, and the text would stay in the search.
     */
    private Integer indexedVersion;

    /** Only for the database: two changes at the same moment cannot overwrite each other. */
    @Version
    private Long lockVersion;

    protected Document() {
        // JPA needs an empty constructor
    }

    public Document(String title) {
        this.title = title;
        this.latestVersion = 1;
    }

    public void addVersion(int version, String newTitle) {
        checkIsLatest(version);
        this.latestVersion++;
        this.title = newTitle;
    }

    public void publish(int version) {
        checkIsLatest(version);
        this.publishedVersion = latestVersion;
        if (indexedVersion == null) {
            markNotIndexed();
        }
    }

    public void unpublish(int version) {
        checkIsLatest(version);
        this.publishedVersion = null;
    }

    /** The search now has the same version as the customers. */
    public void markIndexed() {
        this.indexedVersion = publishedVersion;
    }

    /** The search is empty. IndexJob brings the document there again. */
    public void markNotIndexed() {
        this.indexedVersion = 0;
    }

    public boolean isPublished() {
        return publishedVersion != null;
    }

    private void checkIsLatest(int version) {
        if (version != latestVersion) {
            throw new BusinessRuleException("STALE_VERSION",
                    "Someone else changed this document. Load it again and retry.");
        }
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getLatestVersion() {
        return latestVersion;
    }

    public Integer getPublishedVersion() {
        return publishedVersion;
    }

    public Integer getIndexedVersion() {
        return indexedVersion;
    }
}
