package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.query.ByQueryResponse;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductIndexSetupTest {

    private final ElasticsearchOperations elasticsearch = mock(ElasticsearchOperations.class);
    private final IndexOperations index = mock(IndexOperations.class);
    private final ProductEventReader events = mock(ProductEventReader.class);
    private final ProductIndexSetup setup = new ProductIndexSetup(elasticsearch, events);

    @BeforeEach
    void elasticsearchAnswers() {
        when(elasticsearch.indexOps(ProductDocument.class)).thenReturn(index);
        when(elasticsearch.updateByQuery(any(), any())).thenReturn(mock(ByQueryResponse.class));
        when(events.hasReadAll()).thenReturn(true);
    }

    @Test
    void aNewIndexIsFilledWithAllEvents() {
        when(index.exists()).thenReturn(false, true, true);
        when(events.hasReadAll()).thenReturn(false, false, true);

        setup.prepareIndex();

        InOrder order = inOrder(events, index);
        order.verify(events).readAllAgain();
        order.verify(index).createWithMapping();
        assertTrue(setup.isReady());
        assertTrue(setup.isFilling());

        setup.prepareIndex();
        assertTrue(setup.isFilling());

        setup.prepareIndex();
        assertFalse(setup.isFilling());
        verify(events, times(1)).readAllAgain();
    }

    @Test
    void withoutKafkaThereIsNoNewIndex() {
        when(index.exists()).thenReturn(false);
        doThrow(new IllegalStateException("Kafka is down")).when(events).readAllAgain();

        setup.prepareIndex();

        verify(index, never()).createWithMapping();
        assertFalse(setup.isReady());
    }

    @Test
    void afterAStopInTheMiddleTheIndexIsNotFullYet() {
        when(index.exists()).thenReturn(true);
        when(events.hasReadAll()).thenReturn(false, false, true);

        setup.prepareIndex();
        assertTrue(setup.isFilling());

        setup.prepareIndex();
        assertFalse(setup.isFilling());
        verify(events, never()).readAllAgain();
    }

    @Test
    void ifKafkaIsDownAtTheStartTheSearchStillWorks() {
        when(index.exists()).thenReturn(true);
        when(events.hasReadAll()).thenThrow(new IllegalStateException("Kafka is down"));

        setup.prepareIndex();

        assertTrue(setup.isReady());
        assertFalse(setup.isFilling());
    }

    @Test
    void anIndexThatGetsLostLaterIsFilledToo() {
        when(index.exists()).thenReturn(true, false);

        setup.prepareIndex();
        verify(events, never()).readAllAgain();

        setup.prepareIndex();
        verify(events).readAllAgain();
        verify(index).createWithMapping();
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
