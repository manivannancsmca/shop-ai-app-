package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.query.ByQueryResponse;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductIndexSetupTest {

    private final ElasticsearchOperations elasticsearch = mock(ElasticsearchOperations.class);
    private final IndexOperations index = mock(IndexOperations.class);
    private final ProductIndexSetup setup = new ProductIndexSetup(elasticsearch);

    @BeforeEach
    void elasticsearchAnswers() {
        when(elasticsearch.indexOps(ProductDocument.class)).thenReturn(index);
        when(elasticsearch.updateByQuery(any(), any())).thenReturn(mock(ByQueryResponse.class));
    }

    @Test
    void createsTheIndexWhenItIsMissing() {
        when(index.exists()).thenReturn(false);

        setup.prepareIndex();

        verify(index).createWithMapping();
        assertTrue(setup.isReady());
    }

    @Test
    void anOldIndexOnlyGetsTheNewFields() {
        when(index.exists()).thenReturn(true);

        setup.prepareIndex();

        verify(index).putMapping();
        verify(index, never()).createWithMapping();
        assertTrue(setup.isReady());
    }

    @Test
    void withoutElasticsearchItTriesAgain() {
        when(index.exists()).thenThrow(new DataAccessResourceFailureException("no answer")).thenReturn(true);

        setup.prepareIndex();
        assertFalse(setup.isReady());

        setup.prepareIndex();
        assertTrue(setup.isReady());
    }

    @Test
    void afterItWorkedOnceThereIsNothingToDo() {
        when(index.exists()).thenReturn(true);

        setup.prepareIndex();
        setup.prepareIndex();

        verify(index, times(1)).putMapping();
    }
}
