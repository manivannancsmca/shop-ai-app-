package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.junit.jupiter.api.Test;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductSearchServiceTest {

    private final ElasticsearchOperations elasticsearch = mock(ElasticsearchOperations.class);
    private final TextEmbedder embedder = mock(TextEmbedder.class);
    private final ProductSearchService service =
            new ProductSearchService(elasticsearch, mock(ProductDocumentRepository.class), embedder, 0.55f);

    private final SearchHits<ProductDocument> nothing = hits(0);
    private final SearchHits<ProductDocument> twoProducts = hits(2);

    @Test
    void aShortTextThatFindsSomethingNeedsNoModel() {
        elasticsearchFinds(twoProducts, nothing);

        assertEquals(new ProductSearchResult(twoProducts, false), search("Marlin One"));
        verify(embedder, never()).embedQuestion(anyString());
    }

    @Test
    void wordsFindNothingSoWeSearchByMeaning() {
        elasticsearchFinds(nothing, twoProducts);
        when(embedder.embedQuestion("earbuds")).thenReturn(new float[]{1});

        assertEquals(new ProductSearchResult(twoProducts, true), search("earbuds"));
    }

    @Test
    void withoutTheModelTheSearchByWordsStillWorks() {
        elasticsearchFinds(twoProducts, nothing);
        when(embedder.embedQuestion(anyString())).thenReturn(null);

        assertEquals(new ProductSearchResult(twoProducts, false), search("laptop for a student"));
    }

    @Test
    void threeWordsAreAQuestion() {
        assertTrue(ProductSearchService.isQuestion("laptop for  school"));
        assertFalse(ProductSearchService.isQuestion("Marlin One"));
    }

    private ProductSearchResult search(String text) {
        return service.search(text, null, null, null, SortOption.BEST_MATCH, 0, 20);
    }

    private void elasticsearchFinds(SearchHits<ProductDocument> first, SearchHits<ProductDocument> second) {
        when(elasticsearch.search(any(NativeQuery.class), eq(ProductDocument.class))).thenReturn(first, second);
    }

    @SuppressWarnings("unchecked")
    private static SearchHits<ProductDocument> hits(long total) {
        SearchHits<ProductDocument> hits = mock(SearchHits.class);
        when(hits.getTotalHits()).thenReturn(total);
        return hits;
    }
}
