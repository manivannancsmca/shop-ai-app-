package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

import java.util.Optional;

public interface ProductDocumentRepository extends ElasticsearchRepository<ProductDocument, Long> {

    Optional<ProductDocument> findByIdAndStatus(Long id, String status);
}
