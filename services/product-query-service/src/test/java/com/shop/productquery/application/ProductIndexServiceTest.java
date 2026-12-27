package com.shop.productquery.application;

import com.shop.events.ProductEvent;
import com.shop.productquery.domain.ProductDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductIndexServiceTest {

    private final ProductDocumentRepository repository = mock(ProductDocumentRepository.class);
    private final ProductIndexSetup indexSetup = mock(ProductIndexSetup.class);
    private final ProductIndexService service = new ProductIndexService(repository, indexSetup);

    @BeforeEach
    void indexIsReady() {
        when(indexSetup.isReady()).thenReturn(true);
    }

    @Test
    void savesNewProduct() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        service.apply(eventWithVersion(1));

        verify(repository).save(any());
    }

    @Test
    void savesNewerVersion() {
        when(repository.findById(1L)).thenReturn(Optional.of(documentWithVersion(1)));

        service.apply(eventWithVersion(2));

        verify(repository).save(any());
    }

    @Test
    void skipsSameEventWhenItArrivesTwice() {
        when(repository.findById(1L)).thenReturn(Optional.of(documentWithVersion(2)));

        service.apply(eventWithVersion(2));

        verify(repository, never()).save(any());
    }

    @Test
    void skipsOlderVersion() {
        when(repository.findById(1L)).thenReturn(Optional.of(documentWithVersion(3)));

        service.apply(eventWithVersion(2));

        verify(repository, never()).save(any());
    }

    @Test
    void anEventWaitsUntilTheIndexIsReady() {
        when(indexSetup.isReady()).thenReturn(false);

        // KafkaErrorConfig tries again as long as it gets this exception
        assertThrows(DataAccessResourceFailureException.class, () -> service.apply(eventWithVersion(1)));

        verify(repository, never()).save(any());
    }

    @Test
    void savesTheEmbedding() {
        when(repository.findById(1L)).thenReturn(Optional.of(documentWithVersion(2)));

        service.saveEmbedding(documentWithVersion(2), new float[]{1});

        verify(repository).save(argThat(product -> product.embedding() != null && product.productVersion() == 2));
    }

    @Test
    void anOldEmbeddingDoesNotOverwriteANewerProduct() {
        when(repository.findById(1L)).thenReturn(Optional.of(documentWithVersion(3)));

        service.saveEmbedding(documentWithVersion(2), new float[]{1});

        verify(repository, never()).save(any());
    }

    private ProductEvent eventWithVersion(long version) {
        return new ProductEvent("event-1", "PriceChanged", Instant.now(), 1L, version, "LAP-1042", "Arulon Book 14", "A quiet laptop",
                "Arulon", "Laptops", new BigDecimal("57990"), "INR", "PUBLISHED", Map.of(), "photo-1");
    }

    private ProductDocument documentWithVersion(long version) {
        return new ProductDocument(1L, version, "LAP-1042", "Arulon Book 14", "A quiet laptop",
                "Arulon", "Laptops", new BigDecimal("57990"), "INR", "PUBLISHED", Map.of(), "photo-1", null);
    }
}
