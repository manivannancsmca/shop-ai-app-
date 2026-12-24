package com.shop.rag.application;

import com.shop.rag.domain.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    /** The search has another version than the customers. "is distinct from" is "not equal" that also works with null. */
    @Query("select d from Document d where d.publishedVersion is distinct from d.indexedVersion order by d.id")
    List<Document> findNotIndexed();
}
