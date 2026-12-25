package com.shop.productquery.application;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import com.shop.productquery.domain.ProductDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds products for customers. It only reads and never changes anything.
 * It searches in two ways: by words (good for names and model numbers), and by meaning
 * (finds "earphones for running" when the customer writes "earbuds for jogging").
 */
@Service
public class ProductSearchService {

    private static final String PUBLISHED = "PUBLISHED";
    private static final int MAX_SUGGESTIONS = 5;

    // "mouse" or "Marlin One" is clear, words are enough. "Something for a student" needs the meaning.
    private static final int WORDS_OF_A_QUESTION = 3;
    private static final int MAX_SIMILAR_PRODUCTS = 5;
    // Elasticsearch adds the points of both searches. The points for the meaning are between 0 and 1,
    // the points for words are often above 10. So we make the meaning stronger.
    private static final float MEANING_BOOST = 20;

    private final ElasticsearchOperations elasticsearch;
    private final ProductDocumentRepository repository;
    private final TextEmbedder textEmbedder;
    private final float minSimilarity;

    public ProductSearchService(ElasticsearchOperations elasticsearch, ProductDocumentRepository repository,
                                TextEmbedder textEmbedder, @Value("${search.min-similarity}") float minSimilarity) {
        this.elasticsearch = elasticsearch;
        this.repository = repository;
        this.textEmbedder = textEmbedder;
        this.minSimilarity = minSimilarity;
    }

    public ProductDocument getProduct(Long id) {
        return repository.findByIdAndStatus(id, PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Product " + id + " was not found."));
    }

    /** All filters are optional. A null filter is not used. */
    public ProductSearchResult search(String text, String category, List<String> brands,
                                      BigDecimal maxPrice, SortOption sort, int page, int size) {
        List<Query> filters = createFilters(category, brands, maxPrice);
        PageRequest pageRequest = PageRequest.of(page, size, toSort(sort));

        if (text == null || text.isBlank()) {
            return new ProductSearchResult(find(allProducts(filters), pageRequest), false);
        }
        String searchText = text.trim();
        SearchHits<ProductDocument> byWords = find(byWords(searchText, filters), pageRequest);

        boolean foundNothing = byWords.getTotalHits() == 0;
        if (!foundNothing && !isQuestion(searchText)) {
            return new ProductSearchResult(byWords, false);
        }
        float[] vector = textEmbedder.embedQuestion(searchText);
        if (vector == null) {
            return new ProductSearchResult(byWords, false); // the model is not there, but the search still works
        }
        SearchHits<ProductDocument> byBoth =
                find(byWords(searchText, filters).withKnnSearches(knn -> knn
                        .field("embedding")
                        .queryVector(toList(vector))
                        .k(MAX_SIMILAR_PRODUCTS)
                        .numCandidates(MAX_SIMILAR_PRODUCTS)
                        .similarity(minSimilarity)
                        .filter(filters)
                        .boost(MEANING_BOOST)), pageRequest);
        return new ProductSearchResult(byBoth, foundNothing && byBoth.getTotalHits() > 0);
    }

    /** Product names for the search box. The last word can be incomplete: "marlin fl" finds "Marlin Flex 13". */
    public List<String> suggest(String text) {
        NativeQueryBuilder query = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> b
                        .filter(f -> f.term(t -> t.field("status").value(PUBLISHED)))
                        .must(m -> m.matchBoolPrefix(p -> p.field("name").query(text).operator(Operator.And)))));
        return find(query, PageRequest.of(0, MAX_SUGGESTIONS)).stream()
                .map(hit -> hit.getContent().name())
                .distinct()
                .toList();
    }

    static boolean isQuestion(String text) {
        return text.split("\\s+").length >= WORDS_OF_A_QUESTION;
    }

    private SearchHits<ProductDocument> find(NativeQueryBuilder query, PageRequest pageRequest) {
        return elasticsearch.search(query.withPageable(pageRequest).build(), ProductDocument.class);
    }

    /** A product must pass all of them. They do not change the points. */
    private List<Query> createFilters(String category, List<String> brands, BigDecimal maxPrice) {
        List<Query> filters = new ArrayList<>();
        filters.add(QueryBuilders.term(t -> t.field("status").value(PUBLISHED)));
        if (category != null) {
            filters.add(QueryBuilders.term(t -> t.field("category").value(category)));
        }
        if (brands != null && !brands.isEmpty()) {
            filters.add(anyBrand(brands)._toQuery());
        }
        if (maxPrice != null) {
            filters.add(QueryBuilders.range(r -> r.number(n -> n.field("price").lte(maxPrice.doubleValue()))));
        }
        return filters;
    }

    private NativeQueryBuilder allProducts(List<Query> filters) {
        return NativeQuery.builder().withQuery(q -> q.bool(b -> b.filter(filters)));
    }

    /**
     * A product must match at least one of these. A better match gets more points.
     * name^3 means that a match in the name counts 3 times more.
     */
    private NativeQueryBuilder byWords(String text, List<Query> filters) {
        return NativeQuery.builder().withQuery(q -> q.bool(b -> b
                .filter(filters)
                .should(s -> s.multiMatch(m -> m
                        .query(text)
                        .fields("name^3", "description")
                        .fuzziness("AUTO"))) // allows small typing mistakes
                // "choclate": only words with 6 letters or more may have a mistake. Otherwise "do" would find "Go"
                .should(s -> s.match(m -> m.field("name.words").query(text).fuzziness("AUTO:6,20")))
                .should(s -> s.term(t -> t.field("sku").value(text).caseInsensitive(true).boost(20f)))
                .should(s -> s.term(t -> t.field("brand").value(text).caseInsensitive(true).boost(5f)))
                .minimumShouldMatch("1")));
    }

    private BoolQuery anyBrand(List<String> brands) {
        BoolQuery.Builder anyBrand = new BoolQuery.Builder();
        for (String brand : brands) {
            anyBrand.should(s -> s.term(t -> t.field("brand").value(brand)));
        }
        return anyBrand.build();
    }

    private Sort toSort(SortOption sort) {
        return switch (sort) {
            case BEST_MATCH -> Sort.unsorted(); // Elasticsearch puts the most points first
            case PRICE_LOW_TO_HIGH -> Sort.by("price").ascending();
            case PRICE_HIGH_TO_LOW -> Sort.by("price").descending();
        };
    }

    private List<Float> toList(float[] vector) {
        List<Float> list = new ArrayList<>();
        for (float number : vector) {
            list.add(number);
        }
        return list;
    }
}
