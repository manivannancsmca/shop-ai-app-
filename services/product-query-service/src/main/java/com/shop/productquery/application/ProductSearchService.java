package com.shop.productquery.application;

import co.elastic.clients.elasticsearch._types.ScriptSortType;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.aggregations.AggregationBuilders;
import co.elastic.clients.elasticsearch._types.mapping.FieldType;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.json.JsonData;
import com.shop.productquery.domain.ProductDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchAggregations;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Order;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Finds products for customers. It only reads and never changes anything.
 * It searches in two ways: by words (good for names and model numbers), and by meaning
 * (finds "earphones for running" when the customer writes "earbuds for jogging").
 */
@Service
public class ProductSearchService {

    private static final String PUBLISHED = "PUBLISHED";

    // "mouse" or "Marlin One" is clear, words are enough. "Something for a student" needs the meaning.
    private static final int WORDS_OF_A_QUESTION = 3;
    private static final int MAX_SIMILAR_PRODUCTS = 5;
    private static final int MAX_BRANDS = 100;
    // "New items" are the products that we added last. A new product always gets a higher id than the older ones
    static final int NEW_PRODUCTS = 50;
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

    /**
     * All filters are optional. A null filter is not used.
     *
     * @param stars product id -> average stars, only for the order BEST_RATED
     */
    public ProductSearchResult search(String text, SearchFilter filter, SortOption sort, Map<Long, Double> stars,
                                      int page, int size) {
        List<Query> filters = createFilters(filter);
        PageRequest pageRequest = PageRequest.of(page, size, toSort(sort));

        if (text == null || text.isBlank()) {
            return new ProductSearchResult(find(addStars(allProducts(filters), sort, stars), pageRequest), false);
        }
        String searchText = text.trim();
        SearchHits<ProductDocument> byWords = find(addStars(byWords(searchText, filters), sort, stars), pageRequest);

        boolean foundNothing = byWords.getTotalHits() == 0;
        if (!foundNothing && !isQuestion(searchText)) {
            return new ProductSearchResult(byWords, false);
        }
        float[] vector = textEmbedder.embedQuestion(searchText);
        if (vector == null) {
            return new ProductSearchResult(byWords, false); // the model is not there, but the search still works
        }
        SearchHits<ProductDocument> byBoth =
                find(addStars(byWords(searchText, filters), sort, stars).withKnnSearches(knn -> knn
                        .field("embedding")
                        .queryVector(toList(vector))
                        .k(MAX_SIMILAR_PRODUCTS)
                        .numCandidates(MAX_SIMILAR_PRODUCTS)
                        .similarity(minSimilarity)
                        .filter(filters)
                        .boost(MEANING_BOOST)), pageRequest);
        return new ProductSearchResult(byBoth, foundNothing && byBoth.getTotalHits() > 0);
    }

    static boolean isQuestion(String text) {
        return text.split("\\s+").length >= WORDS_OF_A_QUESTION;
    }

    /** The brands of all products that this search finds, not only of one page. Elasticsearch counts them for us. */
    public List<String> findBrands(String text, String category) {
        ProductSearchResult result = search(text, SearchFilter.onlyCategory(category), SortOption.BEST_MATCH, Map.of(), 0, 1);
        ElasticsearchAggregations aggregations = (ElasticsearchAggregations) result.hits().getAggregations();
        return aggregations.get("brands").aggregation().getAggregate().sterms().buckets().array().stream()
                .map(bucket -> bucket.key().stringValue())
                .sorted()
                .toList();
    }

    private SearchHits<ProductDocument> find(NativeQueryBuilder query, PageRequest pageRequest) {
        // For findBrands. The other searches do not need it, but it costs almost nothing
        query.withAggregation("brands", AggregationBuilders.terms(t -> t.field("brand").size(MAX_BRANDS)));
        return elasticsearch.search(query.withPageable(pageRequest).build(), ProductDocument.class);
    }

    /** A product must pass all of them. They do not change the points. */
    private List<Query> createFilters(SearchFilter filter) {
        List<Query> filters = new ArrayList<>();
        filters.add(QueryBuilders.term(t -> t.field("status").value(PUBLISHED)));
        if (filter.category() != null) {
            filters.add(QueryBuilders.term(t -> t.field("category").value(filter.category())));
        }
        if (filter.brands() != null && !filter.brands().isEmpty()) {
            filters.add(anyBrand(filter.brands())._toQuery());
        }
        if (filter.minPrice() != null) {
            filters.add(QueryBuilders.range(r -> r.number(n -> n.field("price").gte(filter.minPrice().doubleValue()))));
        }
        if (filter.maxPrice() != null) {
            filters.add(QueryBuilders.range(r -> r.number(n -> n.field("price").lte(filter.maxPrice().doubleValue()))));
        }
        if (filter.productIds() != null) {
            List<String> ids = filter.productIds().stream().map(String::valueOf).toList();
            filters.add(QueryBuilders.ids(i -> i.values(ids)));
        }
        if (filter.onlyNew()) {
            double firstNewId = findFirstNewId();
            filters.add(QueryBuilders.range(r -> r.number(n -> n.field("id").gte(firstNewId))));
        }
        return filters;
    }

    /** Looks at all products, not only at the chosen category. 0 if the shop has so few products that all of them are new. */
    private long findFirstNewId() {
        Query published = QueryBuilders.term(t -> t.field("status").value(PUBLISHED));
        PageRequest lastNewProduct = PageRequest.of(NEW_PRODUCTS - 1, 1, toSort(SortOption.NEWEST_FIRST));
        return find(allProducts(List.of(published)), lastNewProduct).stream()
                .findFirst()
                .map(hit -> hit.getContent().id())
                .orElse(0L);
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
                // "ban": a word that is not finished finds bananas first, and only then "bar" as a typing mistake.
                // "dairy": the name of a category or a brand finds its products
                .should(s -> s.multiMatch(m -> m
                        .query(text)
                        .type(TextQueryType.BoolPrefix)
                        .fields("name.typing", "category.typing", "brand.typing")
                        .operator(Operator.And)
                        .boost(10f)))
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
            case BEST_RATED -> Sort.unsorted(); // see addStars
            case PRICE_LOW_TO_HIGH -> Sort.by("price").ascending();
            case PRICE_HIGH_TO_LOW -> Sort.by("price").descending();
            // Elasticsearch knows the field "id" only after the first product. Without this, an empty shop gives an error
            case NEWEST_FIRST -> Sort.by(new Order(Sort.Direction.DESC, "id").withUnmappedType("long"));
        };
    }

    /**
     * Only for the order BEST_RATED. The stars are not in Elasticsearch, so we send them with the search.
     * A product without reviews gets 0 and comes last. With the same stars, the newest product is first.
     */
    private NativeQueryBuilder addStars(NativeQueryBuilder query, SortOption sort, Map<Long, Double> stars) {
        if (sort != SortOption.BEST_RATED) {
            return query;
        }
        SortOptions byStars = SortOptions.of(s -> s.script(best -> best
                .type(ScriptSortType.Number)
                .order(SortOrder.Desc)
                .script(script -> script
                        .source(source -> source.scriptString(
                                "params.stars.getOrDefault(String.valueOf(doc['id'].value), 0.0)"))
                        .params("stars", JsonData.of(stars)))));
        SortOptions byId = SortOptions.of(s -> s.field(f -> f.field("id").order(SortOrder.Desc).unmappedType(FieldType.Long)));
        return query.withSort(byStars, byId);
    }

    private List<Float> toList(float[] vector) {
        List<Float> list = new ArrayList<>();
        for (float number : vector) {
            list.add(number);
        }
        return list;
    }
}
