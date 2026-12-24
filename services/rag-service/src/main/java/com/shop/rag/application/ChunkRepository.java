package com.shop.rag.application;

import com.shop.rag.domain.Chunk;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface ChunkRepository extends ElasticsearchRepository<Chunk, String> {

    void deleteByDocumentId(Long documentId);

    void deleteByDocumentIdAndVersionNot(Long documentId, int version);
}
