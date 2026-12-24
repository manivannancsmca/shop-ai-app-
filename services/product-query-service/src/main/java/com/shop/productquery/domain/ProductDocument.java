package com.shop.productquery.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.KnnAlgorithmType;
import org.springframework.data.elasticsearch.annotations.KnnIndexOptions;
import org.springframework.data.elasticsearch.annotations.KnnSimilarity;

import java.math.BigDecimal;
import java.util.Map;

/**
 * A copy of a product, stored in Elasticsearch and made for searching.
 *
 * Text    = split into words, for searching. The "english" analyzer also matches laptop and laptops.
 * Keyword = kept as one value, for exact filters.
 *
 * embedding is the meaning of the product as a list of 768 numbers. Products with a similar meaning have similar numbers.
 * FLAT = compare with every product. This is exact, and fast enough for some thousand products.
 *
 * alwaysWriteMapping: when we add a field, an old index gets it at the next start.
 */
@Document(indexName = "products", alwaysWriteMapping = true)
public record ProductDocument(
        @Id Long id,
        @Field(type = FieldType.Long) Long productVersion,
        @Field(type = FieldType.Keyword) String sku,
        @Field(type = FieldType.Text, analyzer = "english") String name,
        @Field(type = FieldType.Text, analyzer = "english") String description,
        @Field(type = FieldType.Keyword) String brand,
        @Field(type = FieldType.Keyword) String category,
        @Field(type = FieldType.Scaled_Float, scalingFactor = 100) BigDecimal price,
        @Field(type = FieldType.Keyword) String currency,
        @Field(type = FieldType.Keyword) String status,
        @Field(type = FieldType.Flattened) Map<String, String> attributes,
        @Field(type = FieldType.Keyword) String photoId, // null if there is no photo
        @Field(type = FieldType.Dense_Vector, dims = 768, knnSimilarity = KnnSimilarity.COSINE,
                knnIndexOptions = @KnnIndexOptions(type = KnnAlgorithmType.FLAT))
        float[] embedding) { // null until EmbeddingJob has made it

    /** The text that tells the model what this product is. */
    public String textForMeaning() {
        return name + ". " + category + ". " + description + " " + attributes;
    }

    public ProductDocument withEmbedding(float[] newEmbedding) {
        return new ProductDocument(id, productVersion, sku, name, description, brand, category, price, currency,
                status, attributes, photoId, newEmbedding);
    }
}
