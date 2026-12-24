package com.shop.rag.application;

import com.shop.rag.domain.DocumentVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, Long> {

    DocumentVersion findByDocumentIdAndVersion(Long documentId, int version);

    @Query("select v from DocumentVersion v join Document d on d.id = v.documentId "
            + "where v.version = d.publishedVersion order by v.title")
    List<DocumentVersion> findPublished();
}
