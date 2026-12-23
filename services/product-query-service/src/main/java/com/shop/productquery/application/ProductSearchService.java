package com.shop.productquery.application;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import com.shop.productquery.domain.ProductDocument;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/** Finds products for customers. It only reads and never changes anything. */
@Service
public class ProductSearchService {

    private static final String PUBLISHED = "PUBLISHED";

    private final ElasticsearchOperations elasticsearch;
    private final ProductDocumentRepository repository;

    public ProductSearchService(ElasticsearchOperations elasticsearch, ProductDocumentRepository repository) {
        this.elasticsearch = elasticsearch;
        this.repository = repository;
    }

    public ProductDocument getProduct(Long id) {
        return repository.findByIdAndStatus(id, PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Product " + id + " was not found."));
    }

    /** All filters are optional. A null filter is not used. */
    public SearchHits<ProductDocument> search(String text, String category, List<String> brands,
                                              BigDecimal maxPrice, SortOption sort, int page, int size) {
        BoolQuery.Builder query = new BoolQuery.Builder();

        // Filters: a product must pass all of them. They do not change the score.
        query.filter(f -> f.term(t -> t.field("status").value(PUBLISHED)));
        if (category != null) {
            query.filter(f -> f.term(t -> t.field("category").value(category)));
        }
        if (brands != null && !brands.isEmpty()) {
            query.filter(f -> f.bool(anyBrand(brands)));
        }
        if (maxPrice != null) {
            query.filter(f -> f.range(r -> r.number(n -> n.field("price").lte(maxPrice.doubleValue()))));
        }

        // Text search: a product must match at least one of these. A better match gets a higher score.
        // name^3 means that a match in the name counts 3 times more.
        if (text != null && !text.isBlank()) {
            String searchText = text.trim();
            query.should(s -> s.multiMatch(m -> m
                    .query(searchText)
                    .fields("name^3", "description")
                    .fuzziness("AUTO"))); // allows small typing mistakes
            query.should(s -> s.term(t -> t.field("sku").value(searchText).caseInsensitive(true).boost(20f)));
            query.should(s -> s.term(t -> t.field("brand").value(searchText).caseInsensitive(true).boost(5f)));
            query.minimumShouldMatch("1");
        }

        NativeQueryBuilder builder = NativeQuery.builder()
                .withQuery(query.build()._toQuery())
                .withPageable(PageRequest.of(page, size));
        if (sort == SortOption.PRICE_LOW_TO_HIGH) {
            builder.withSort(Sort.by("price").ascending());
        } else if (sort == SortOption.PRICE_HIGH_TO_LOW) {
            builder.withSort(Sort.by("price").descending());
        }
        return elasticsearch.search(builder.build(), ProductDocument.class);
    }

    private BoolQuery anyBrand(List<String> brands) {
        BoolQuery.Builder anyBrand = new BoolQuery.Builder();
        for (String brand : brands) {
            anyBrand.should(s -> s.term(t -> t.field("brand").value(brand)));
        }
        return anyBrand.build();
    }
}
