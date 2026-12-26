package com.shop.productquery.application;

import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.elasticsearch.core.search.FieldCollapse;
import com.shop.productquery.domain.ProductDocument;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilter;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Product names, categories and brands for the search box, while the customer is typing.
 * First we look for exactly these letters: "ban" finds "Fresh Bananas". Only if nothing has them,
 * we allow typing mistakes: "bananna" also finds "Fresh Bananas". So a correct word never gets wrong suggestions.
 */
@Service
public class SuggestionService {

    private static final int MAX_PRODUCTS = 6;
    private static final int MAX_CATEGORIES = 2;
    private static final int MAX_BRANDS = 2;
    // With mistakes allowed, "panner" finds "Paneer", but also "Toilet Paper" with few points.
    // We measured 26 words: what has less than 60% of the best points is never what the customer means
    private static final double MIN_PART_OF_BEST_SCORE = 0.6;

    private final ElasticsearchOperations elasticsearch;

    public SuggestionService(ElasticsearchOperations elasticsearch) {
        this.elasticsearch = elasticsearch;
    }

    public List<Suggestion> suggest(String text) {
        if (text.isBlank()) {
            return List.of();
        }
        List<Suggestion> exact = find(false,
                // "name" also knows that strawberry and strawberries are the same
                startsWith(text, "name.typing", "name"),
                startsWith(text, "category.typing"),
                startsWith(text, "brand.typing"));
        if (!exact.isEmpty()) {
            return exact;
        }
        return find(true,
                startsNearlyWith(text, "name.typing"),
                startsNearlyWith(text, "category.typing"),
                startsNearlyWith(text, "brand.typing"));
    }

    /** Every word must be there, in any order. The last word can be incomplete: "milk fr" finds "Fresh Milk". */
    private Query startsWith(String text, String... fields) {
        return QueryBuilders.multiMatch(m -> m
                .query(text)
                .type(TextQueryType.BoolPrefix)
                .fields(List.of(fields))
                .operator(Operator.And));
    }

    /**
     * Elasticsearch saves all beginnings of a word in "_index_prefix": t, to, tom, toma... So "tomatt" is close to "tomat".
     * If a whole word is close too, there are more points: for "mlik", "Milk" is better than "Milkshake".
     */
    private Query startsNearlyWith(String text, String field) {
        return QueryBuilders.bool(b -> b
                .must(isNearly(text, field + "._index_prefix"))
                .should(isNearly(text, field)));
    }

    /**
     * AUTO:3,5 = one mistake from 3 letters on, two mistakes from 5 letters on. The first letter must be right.
     * top_terms_boost: the points say only how close the word is, and not how rare it is.
     */
    private Query isNearly(String text, String field) {
        return QueryBuilders.match(m -> m
                .field(field)
                .query(text)
                .analyzer("standard")
                .operator(Operator.And)
                .fuzziness("AUTO:3,5")
                .prefixLength(1)
                .fuzzyRewrite("top_terms_boost_50"));
    }

    /** Sends the three questions in one call, so a customer waits only once. */
    private List<Suggestion> find(boolean corrected, Query inName, Query inCategory, Query inBrand) {
        List<SearchHits<ProductDocument>> answers = elasticsearch.multiSearch(List.of(
                publishedWith(inName, "name", MAX_PRODUCTS).build(),
                // Many products have the same category. "Collapse" gives us only one of them
                publishedWith(inCategory, "category", MAX_CATEGORIES).withFieldCollapse(oneFor("category")).build(),
                publishedWith(inBrand, "brand", MAX_BRANDS).withFieldCollapse(oneFor("brand")).build()
        ), ProductDocument.class);

        double minScore = 0;
        if (corrected) {
            double bestScore = answers.stream().mapToDouble(SearchHits::getMaxScore).filter(Double::isFinite).max().orElse(0);
            minScore = bestScore * MIN_PART_OF_BEST_SCORE;
        }
        List<Suggestion> suggestions = new ArrayList<>();
        addTo(suggestions, answers.get(0), minScore, SuggestionType.PRODUCT, ProductDocument::name, corrected);
        addTo(suggestions, answers.get(1), minScore, SuggestionType.CATEGORY, ProductDocument::category, corrected);
        addTo(suggestions, answers.get(2), minScore, SuggestionType.BRAND, ProductDocument::brand, corrected);
        return suggestions;
    }

    /** Only published products: nobody may see the name of a product that is not in the shop yet. */
    private NativeQueryBuilder publishedWith(Query query, String field, int max) {
        return NativeQuery.builder()
                .withQuery(q -> q.bool(b -> b
                        .filter(f -> f.term(t -> t.field("status").value("PUBLISHED")))
                        .must(query)))
                .withSourceFilter(FetchSourceFilter.of(true, new String[]{field}, null)) // we need no other field
                .withPageable(PageRequest.of(0, max));
    }

    private FieldCollapse oneFor(String field) {
        return FieldCollapse.of(c -> c.field(field));
    }

    private void addTo(List<Suggestion> suggestions, SearchHits<ProductDocument> hits, double minScore,
                       SuggestionType type, Function<ProductDocument, String> toText, boolean corrected) {
        hits.stream()
                .filter(hit -> hit.getScore() >= minScore)
                .map(SearchHit::getContent)
                .map(toText)
                .distinct() // two products can have the same name
                .forEach(text -> suggestions.add(new Suggestion(type, text, corrected)));
    }
}
