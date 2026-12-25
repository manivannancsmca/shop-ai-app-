package com.shop.order.application;

import com.shop.order.domain.OrderStatus;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OrderSearchServiceTest {

    private final OrderFinder finder = mock(OrderFinder.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderSearchService service = new OrderSearchService(finder, orders);

    @Test
    void anOrderNumberFindsOnlyThisOrder() {
        when(orders.existsById(10001L)).thenReturn(true);

        assertEquals(1, service.search(" kd-10001 ", null, 0, 20).total());
        assertEquals(1, service.search("10001", null, 0, 20).total());
        assertEquals(0, service.search("10001", OrderStatus.SHIPPED, 0, 20).total());
        verifyNoInteractions(finder);
    }

    @Test
    void aNumberThatIsNoOrderCanBeAMobileNumber() {
        when(finder.findByWords(List.of("w_9876543210"), null, 1001)).thenReturn(List.of(7L));

        assertEquals(1, service.search("9876543210", null, 0, 20).total());
    }

    @Test
    void aTrackingNumberComesBeforeTheWords() {
        when(finder.findByTrackingNumber("BD-1001", null, 1001)).thenReturn(List.of(5L));

        service.search("BD-1001", null, 0, 20);

        verify(orders).findByIdInOrderByIdDesc(List.of(5L));
    }

    @Test
    void thePagesEndAtTheLastResult() {
        when(finder.findByWords(List.of("w_ravi"), null, 1001)).thenReturn(List.of(5L, 4L, 3L));

        assertFalse(service.search("ravi", null, 1, 2).hasMore());
        verify(orders).findByIdInOrderByIdDesc(List.of(3L));

        service.search("ravi", null, Integer.MAX_VALUE, 100);
        verify(orders).findByIdInOrderByIdDesc(List.of());
    }

    @Test
    void aVeryCommonWordStopsAt1000() {
        when(finder.findByWords(List.of("w_chennai"), null, 1001))
                .thenReturn(LongStream.rangeClosed(1, 1001).boxed().toList());

        OrderSearchService.Result result = service.search("Chennai", null, 0, 20);

        assertEquals(1000, result.total());
        assertTrue(result.hasMore());
    }
}
