package com.shop.rag.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.KnnAlgorithmType;
import org.springframework.data.elasticsearch.annotations.KnnIndexOptions;
import org.springframework.data.elasticsearch.annotations.KnnSimilarity;

/**
 * A small part of a published document, stored in Elasticsearch.
 *
 * The id is "document-version-number", so saving the same part twice makes no copy.
 * embedding is the meaning of the text as a list of 768 numbers. Texts with a similar meaning have similar numbers.
 * FLAT = compare with every part. This is exact, and fast enough for some thousand parts.
 * createIndex = false: IndexJob creates the index. If Spring did it, the service could not start without Elasticsearch.
 */
@Document(indexName = "knowledge", createIndex = false)
public record Chunk(
        @Id String id,
        @Field(type = FieldType.Long) Long documentId,
        @Field(type = FieldType.Integer) int version,
        @Field(type = FieldType.Text, analyzer = "english") String title,
        @Field(type = FieldType.Text, analyzer = "english") String section,
        @Field(type = FieldType.Text, analyzer = "english") String text,
        @Field(type = FieldType.Keyword) String embeddingModel,
        @Field(type = FieldType.Dense_Vector, dims = 768, knnSimilarity = KnnSimilarity.COSINE,
                knnIndexOptions = @KnnIndexOptions(type = KnnAlgorithmType.FLAT)) float[] embedding) {
}
