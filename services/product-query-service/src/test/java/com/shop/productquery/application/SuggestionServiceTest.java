package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.junit.jupiter.api.Test;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** What Elasticsearch finds for a typing mistake cannot be tested here, because this test has no Elasticsearch. */
class SuggestionServiceTest {

    private final ElasticsearchOperations elasticsearch = mock(ElasticsearchOperations.class);
    private final SuggestionService service = new SuggestionService(elasticsearch);

    private final SearchHits<ProductDocument> nothing = hits();

    @Test
    void theExactLettersAreEnough() {
        elasticsearchFinds(List.of(hits(hit("Dark Chocolate", 1), hit("Dark Chocolate", 1)), hits(hit("Milk", 1)), nothing), null);

        assertEquals(List.of(
                new Suggestion(SuggestionType.PRODUCT, "Dark Chocolate", false),
                new Suggestion(SuggestionType.CATEGORY, "Category of Milk", false)), service.suggest("choc"));
        verify(elasticsearch, times(1)).multiSearch(anyList(), eq(ProductDocument.class));
    }

    @Test
    void onlyWithoutAnExactResultWeAllowTypingMistakes() {
        elasticsearchFinds(List.of(nothing, nothing, nothing),
                List.of(hits(hit("Paneer", 2.6f), hit("Toilet Paper", 0.6f)), hits(hit("Pantry", 0.6f)), nothing));

        assertEquals(List.of(new Suggestion(SuggestionType.PRODUCT, "Paneer", true)), service.suggest("panner"));
    }

    @Test
    void nothingIsClose() {
        elasticsearchFinds(List.of(nothing, nothing, nothing), List.of(nothing, nothing, nothing));

        assertEquals(List.of(), service.suggest("xyzzy"));
    }

    @Test
    void spacesAreNoQuestion() {
        assertEquals(List.of(), service.suggest("  "));
        verifyNoInteractions(elasticsearch);
    }

    private void elasticsearchFinds(List<SearchHits<ProductDocument>> exact, List<SearchHits<ProductDocument>> close) {
        when(elasticsearch.multiSearch(anyList(), eq(ProductDocument.class))).thenReturn(exact, close);
    }

    @SafeVarargs
    private static SearchHits<ProductDocument> hits(SearchHit<ProductDocument>... found) {
        // Elasticsearch gives no points at all when it finds nothing
        float maxScore = found.length == 0 ? Float.NaN : found[0].getScore();
        SearchHits<ProductDocument> hits = mock(SearchHits.class);
        when(hits.stream()).thenAnswer(_ -> Stream.of(found));
        when(hits.getMaxScore()).thenReturn(maxScore);
        return hits;
    }

    private static SearchHit<ProductDocument> hit(String name, float score) {
        ProductDocument product = new ProductDocument(1L, null, null, name, null, "Brand of " + name,
                "Category of " + name, null, null, null, null, null, null);
        SearchHit<ProductDocument> hit = mock(SearchHit.class);
        when(hit.getContent()).thenReturn(product);
        when(hit.getScore()).thenReturn(score);
        return hit;
    }
}
