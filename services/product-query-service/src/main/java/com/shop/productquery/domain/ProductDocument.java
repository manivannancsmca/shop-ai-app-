package com.shop.productquery.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.math.BigDecimal;
import java.util.Map;

/**
 * A copy of a product, stored in Elasticsearch and made for searching.
 *
 * Text    = split into words, for searching. The "english" analyzer also matches laptop and laptops.
 * Keyword = kept as one value, for exact filters.
 */
@Document(indexName = "products")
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
        @Field(type = FieldType.Keyword) String photoId) { // null if there is no photo
}
