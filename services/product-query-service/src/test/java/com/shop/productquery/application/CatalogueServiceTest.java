package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CatalogueServiceTest {

    private final ProductSearchService search = mock(ProductSearchService.class);
    private final SuggestionService suggestions = mock(SuggestionService.class);
    private final BackupProductClient backup = mock(BackupProductClient.class);
    private final CatalogueService service = new CatalogueService(search, suggestions, backup);

    @BeforeEach
    void elasticsearchIsDown() {
        when(search.search(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new DataAccessResourceFailureException("Connection refused"));
        when(backup.find(null, "Bakery")).thenReturn(List.of(
                product(1, "Rolls", "Oven House", 40), product(2, "Cake", "Oven House", 300),
                product(3, "Bread", "Other", 50)));
    }

    @Test
    void showsTheListFromMySqlAndSaysThatItIsLimited() {
        CataloguePage page = service.search(null, "Bakery", null, null, SortOption.BEST_MATCH, 0, 2);

        assertEquals(List.of("Bread", "Cake"), names(page));
        assertEquals(3, page.total());
        assertTrue(page.limited());
    }

    @Test
    void theFiltersStillWork() {
        CataloguePage page = service.search(null, "Bakery", List.of("Oven House"), new BigDecimal("100"),
                SortOption.PRICE_LOW_TO_HIGH, 0, 20);

        assertEquals(List.of("Rolls"), names(page));
    }

    @Test
    void theBrandsAlsoComeFromMySql() {
        when(search.findBrands(null, "Bakery")).thenThrow(new DataAccessResourceFailureException("Connection refused"));

        assertEquals(List.of("Other", "Oven House"), service.findBrands(null, "Bakery")); // each brand only once
    }

    @Test
    void afterAnErrorItDoesNotAskElasticsearchAgainAtOnce() {
        service.search(null, "Bakery", null, null, SortOption.BEST_MATCH, 0, 20);
        service.search(null, "Bakery", null, null, SortOption.BEST_MATCH, 0, 20);

        verify(search, times(1)).search(any(), any(), any(), any(), any(), anyInt(), anyInt());
        assertEquals(List.of(), service.suggest("bre"));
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
