package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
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
        Order order = placedAt("2026-12-10T05:00:00Z");
        when(orders.findById(10001L)).thenReturn(Optional.of(order));

        assertEquals(1, service.search(" kd-10001 ", null, ListOptions.NONE, 0, 20).total());
        assertEquals(1, service.search("10001", null, ListOptions.NONE, 0, 20).total());
        assertEquals(0, service.search("10001", OrderStatus.SHIPPED, ListOptions.NONE, 0, 20).total());
        verifyNoInteractions(finder);
    }

    @Test
    void aNumberThatIsNoOrderCanBeAMobileNumber() {
        when(finder.findByWords(List.of("w_9876543210"), null, ListOptions.NONE, 1001)).thenReturn(List.of(7L));

        assertEquals(1, service.search("9876543210", null, ListOptions.NONE, 0, 20).total());
    }

    @Test
    void aTrackingNumberComesBeforeTheWords() {
        when(finder.findByTrackingNumber("BD-1001", null, ListOptions.NONE, 1001)).thenReturn(List.of(5L));

        service.search("BD-1001", null, ListOptions.NONE, 0, 20);

        verify(orders).findByIdInOrderByIdDesc(List.of(5L));
    }

    @Test
    void thePagesEndAtTheLastResult() {
        when(finder.findByWords(List.of("w_ravi"), null, ListOptions.NONE, 1001)).thenReturn(List.of(5L, 4L, 3L));

        assertFalse(service.search("ravi", null, ListOptions.NONE, 1, 2).hasMore());
        verify(orders).findByIdInOrderByIdDesc(List.of(3L));

        service.search("ravi", null, ListOptions.NONE, Integer.MAX_VALUE, 100);
        verify(orders).findByIdInOrderByIdDesc(List.of());
    }

    @Test
    void aVeryCommonWordStopsAt1000() {
        when(finder.findByWords(List.of("w_chennai"), null, ListOptions.NONE, 1001))
                .thenReturn(LongStream.rangeClosed(1, 1001).boxed().toList());

        OrderSearchService.Result result = service.search("Chennai", null, ListOptions.NONE, 0, 20);

        assertEquals(1000, result.total());
        assertTrue(result.hasMore());
    }

    @Test
    void anOrderNumberMustBeInTheChosenDays() {
        Order order = placedAt("2026-12-10T05:00:00Z");
        when(orders.findById(10001L)).thenReturn(Optional.of(order));
        LocalDate day = LocalDate.of(2026, 12, 10);

        assertEquals(1, service.search("10001", null, new ListOptions(day, day, null, false, null, null), 0, 20).total());
        assertEquals(0, service.search("10001", null, new ListOptions(day.plusDays(1), null, null, false, null, null), 0, 20).total());
    }

    @Test
    void anOrderNumberMustHaveTheChosenPrice() {
        Order order = placedAt("2026-12-10T05:00:00Z");
        when(order.getTotal()).thenReturn(new BigDecimal("250.0000"));
        when(orders.findById(10001L)).thenReturn(Optional.of(order));
        BigDecimal price = new BigDecimal("250");

        assertEquals(1, service.search("10001", null, new ListOptions(null, null, null, false, price, price), 0, 20).total());
        assertEquals(0, service.search("10001", null, new ListOptions(null, null, null, false, null, BigDecimal.TEN), 0, 20).total());
    }

    @Test
    void theDatabaseSortsAllFoundOrders() {
        ListOptions highestTotal = new ListOptions(null, null, "total", true, null, null);
        when(finder.findByWords(List.of("w_ravi"), null, highestTotal, 1001)).thenReturn(List.of(5L, 4L, 3L));
        PageRequest secondPage = PageRequest.of(1, 2, Sort.by("total", "id").descending());
        when(orders.findByIdIn(List.of(5L, 4L, 3L), secondPage)).thenReturn(Page.empty());

        assertEquals(3, service.search("ravi", null, highestTotal, 1, 2).total());
        verify(orders).findByIdIn(List.of(5L, 4L, 3L), secondPage);
    }

    private static Order placedAt(String time) {
        Order order = mock(Order.class);
        when(order.getId()).thenReturn(10001L);
        when(order.getStatus()).thenReturn(OrderStatus.CONFIRMED);
        when(order.getPlacedAt()).thenReturn(Instant.parse(time));
        return order;
    }
}
