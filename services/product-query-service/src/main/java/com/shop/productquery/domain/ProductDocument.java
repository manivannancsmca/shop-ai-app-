package com.shop.productquery.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.InnerField;
import org.springframework.data.elasticsearch.annotations.KnnAlgorithmType;
import org.springframework.data.elasticsearch.annotations.KnnIndexOptions;
import org.springframework.data.elasticsearch.annotations.KnnSimilarity;
import org.springframework.data.elasticsearch.annotations.MultiField;

import java.math.BigDecimal;
import java.util.Map;

/**
 * A copy of a product, stored in Elasticsearch and made for searching.
 *
 * Text    = split into words, for searching. The "english" analyzer also matches laptop and laptops.
 * Keyword = kept as one value, for exact filters.
 *
 * name.words = the name again, but with full words. The "english" analyzer makes "chocol" from "chocolate", and
 * "choclat" from "choclate". These two are too different, so it could not find this typing mistake.
 *
 * name.typing, brand.typing, category.typing = also with all beginnings of the words, for SuggestionService.
 *
 * embedding is the meaning of the product as a list of 768 numbers. Products with a similar meaning have similar numbers.
 * FLAT = compare with every product. This is exact, and fast enough for some thousand products.
 *
 * createIndex = false: ProductIndexSetup creates the index. When we add a field, it adds it to an old index too.
 */
@Document(indexName = "products", createIndex = false)
public record ProductDocument(
        @Id Long id,
        @Field(type = FieldType.Long) Long productVersion,
        @Field(type = FieldType.Keyword) String sku,
        @MultiField(mainField = @Field(type = FieldType.Text, analyzer = "english"),
                otherFields = {
                        @InnerField(suffix = "words", type = FieldType.Text, analyzer = "standard"),
                        @InnerField(suffix = "typing", type = FieldType.Search_As_You_Type)})
        String name,
        @Field(type = FieldType.Text, analyzer = "english") String description,
        @MultiField(mainField = @Field(type = FieldType.Keyword),
                otherFields = @InnerField(suffix = "typing", type = FieldType.Search_As_You_Type))
        String brand,
        @MultiField(mainField = @Field(type = FieldType.Keyword),
                otherFields = @InnerField(suffix = "typing", type = FieldType.Search_As_You_Type))
        String category,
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
