package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.elasticsearch.UncategorizedElasticsearchException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CatalogueServiceTest {

    private final ProductSearchService search = mock(ProductSearchService.class);
    private final SuggestionService suggestions = mock(SuggestionService.class);
    private final BackupProductClient backup = mock(BackupProductClient.class);
    private final StockClient stock = mock(StockClient.class);
    private final ProductIndexSetup indexSetup = mock(ProductIndexSetup.class);
    private final CatalogueService service = new CatalogueService(search, suggestions, backup, stock, indexSetup);

    @BeforeEach
    void elasticsearchIsDown() {
        when(search.search(any(), any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new DataAccessResourceFailureException("Connection refused"));
        when(backup.find(null, "Bakery")).thenReturn(List.of(
                product(1, "Rolls", "Oven House", 40), product(2, "Cake", "Oven House", 300),
                product(3, "Bread", "Other", 50)));
    }

    @Test
    void showsTheListFromMySqlAndSaysThatItIsLimited() {
        CataloguePage page = service.search(null, SearchFilter.onlyCategory("Bakery"), SortOption.BEST_MATCH, 0, 2);

        assertEquals(List.of("Bread", "Cake"), names(page));
        assertEquals(3, page.total());
        assertTrue(page.limited());
    }

    @Test
    void aHalfFullIndexIsNotUsed() {
        when(indexSetup.isFilling()).thenReturn(true);

        assertTrue(service.search(null, SearchFilter.onlyCategory("Bakery"), SortOption.BEST_MATCH, 0, 2).limited());
        verifyNoInteractions(search);
    }

    @Test
    void theFiltersStillWork() {
        SearchFilter cheap = new SearchFilter("Bakery", List.of("Oven House"), null, new BigDecimal("100"), false, null);
        assertEquals(List.of("Rolls"), names(service.search(null, cheap, SortOption.PRICE_LOW_TO_HIGH, 0, 20)));

        SearchFilter from50 = new SearchFilter("Bakery", null, new BigDecimal("50"), null, false, null);
        assertEquals(List.of("Bread", "Cake"), names(service.search(null, from50, SortOption.PRICE_LOW_TO_HIGH, 0, 20)));

        SearchFilter withStars = new SearchFilter("Bakery", null, null, null, false, List.of(2L, 7L));
        assertEquals(List.of("Cake"), names(service.search(null, withStars, SortOption.BEST_MATCH, 0, 20)));
    }

    @Test
    void withoutTheseFiltersWeAskNoOtherService() {
        assertNull(service.findAllowedProducts(null, false));
        verifyNoInteractions(backup, stock);
    }

    @Test
    void aProductMustHaveTheStarsAndBeInStock() {
        when(backup.findRatedProducts(4)).thenReturn(List.of(1L, 2L, 3L));
        when(stock.findProductsInStock()).thenReturn(List.of(2L, 3L, 4L));

        assertEquals(List.of(1L, 2L, 3L), service.findAllowedProducts(4, false));
        assertEquals(List.of(2L, 3L, 4L), service.findAllowedProducts(null, true));
        assertEquals(List.of(2L, 3L), service.findAllowedProducts(4, true));
    }

    @Test
    void theNewestProductsHaveTheHighestIds() {
        when(backup.find(null, "Bakery")).thenReturn(LongStream.rangeClosed(1, 60)
                .mapToObj(id -> product(id, "Cake " + id, "Oven House", 40)).toList());
        SearchFilter onlyNew = new SearchFilter("Bakery", null, null, null, true, null);

        CataloguePage page = service.search(null, onlyNew, SortOption.NEWEST_FIRST, 0, 2);

        assertEquals(List.of("Cake 60", "Cake 59"), names(page));
        assertEquals(50, page.total());
    }

    @Test
    void productsWithoutReviewsAreAfterTheBestRatedOnes() {
        when(backup.getAllRatings()).thenReturn(List.of(new ProductRating(1L, 3.5), new ProductRating(3L, 4.8)));

        CataloguePage page = service.search(null, SearchFilter.onlyCategory("Bakery"), SortOption.BEST_RATED, 0, 20);

        assertEquals(List.of("Bread", "Rolls", "Cake"), names(page));
    }

    @Test
    void theBrandsAlsoComeFromMySql() {
        when(search.findBrands(null, "Bakery")).thenThrow(new DataAccessResourceFailureException("Connection refused"));

        assertEquals(List.of("Other", "Oven House"), service.findBrands(null, "Bakery")); // each brand only once
    }

    @Test
    void afterAnErrorItDoesNotAskElasticsearchAgainAtOnce() {
        service.search(null, SearchFilter.onlyCategory("Bakery"), SortOption.BEST_MATCH, 0, 20);
        service.search(null, SearchFilter.onlyCategory("Bakery"), SortOption.BEST_MATCH, 0, 20);

        verify(search, times(1)).search(any(), any(), any(), any(), anyInt(), anyInt());
        assertEquals(List.of(), service.suggest("bre"));
    }

    @Test
    void oneBadSearchDoesNotStopTheSearchForTheOthers() {
        SearchFilter filter = SearchFilter.onlyCategory("Bakery");
        doThrow(new UncategorizedElasticsearchException("Bad request", 400, "", null))
                .when(search).search("bad", filter, SortOption.BEST_MATCH, Map.of(), 0, 20);
        when(suggestions.suggest("bre")).thenReturn(List.of(new Suggestion(SuggestionType.PRODUCT, "Bread", false)));

        assertTrue(service.search("bad", filter, SortOption.BEST_MATCH, 0, 20).limited());

        assertEquals(1, service.suggest("bre").size()); // this still asks Elasticsearch
    }

    @Test
    void aProductThatIsNotThereIsNoReasonForTheBackup() {
        when(search.getProduct(9L)).thenThrow(new NotFoundException("Product 9 was not found."));

        assertThrows(NotFoundException.class, () -> service.getProduct(9L));
        verifyNoInteractions(backup);
    }

    private List<String> names(CataloguePage page) {
        return page.products().stream().map(ProductDocument::name).toList();
    }

    private BackupProduct product(long id, String name, String brand, int price) {
        return new BackupProduct(id, "GRO-" + id, name, "", brand, "Bakery", BigDecimal.valueOf(price), "INR",
                "PUBLISHED", Map.of(), null, 0L);
    }
}
