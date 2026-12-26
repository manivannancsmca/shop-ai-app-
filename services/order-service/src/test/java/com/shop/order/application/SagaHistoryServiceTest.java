package com.shop.order.application;

import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.Quote;
import com.shop.order.domain.SagaEvent;
import com.shop.order.domain.WaitingFor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SagaHistoryServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final SagaEventRepository events = mock(SagaEventRepository.class);
    private final SagaHistoryService service = new SagaHistoryService(orders, events, Duration.ofMinutes(20));

    private Order order;

    @BeforeEach
    void aNewOrder() {
        List<OrderItem> items = List.of(new OrderItem(1L, "BR-1", "Whole Wheat Bread", new BigDecimal("45"), 2, false));
        DeliveryAddress address = new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");
        order = new Order(new Quote("customer-1", items, address, null, "INR", Instant.now().plusSeconds(900), null), "key-1");
        when(orders.findById(1L)).thenReturn(Optional.of(order));
    }

    @Test
    void theOrderWaitsForOneServiceAfterTheOther() {
        assertEquals(WaitingFor.STOCK, service.getSaga(1L).waitingFor());
        order.markStockReserved();
        assertEquals(WaitingFor.PAYMENT, service.getSaga(1L).waitingFor());
        order.confirm();
        assertNull(service.getSaga(1L).waitingFor());
        order.cancel("The shop cancelled your order.");
        assertEquals(WaitingFor.REFUND, service.getSaga(1L).waitingFor());
    }

    @Test
    void aCancelledOrderWaitsUntilItsItemsAreBack() {
        order.markStockReserved();
        order.cancel("You cancelled the order.");

        eventsAre("OrderPlaced", "StockReserved", "OrderCancelled");
        assertEquals(WaitingFor.STOCK_BACK, service.getSaga(1L).waitingFor());
        eventsAre("OrderPlaced", "StockReserved", "OrderCancelled", "StockReleased");
        assertNull(service.getSaga(1L).waitingFor());
    }

    @Test
    void withoutReservedItemsNothingMustComeBack() {
        order.cancel("Not enough stock.");
        eventsAre("OrderPlaced", "StockRejected", "OrderCancelled");

        assertNull(service.getSaga(1L).waitingFor());
    }

    @Test
    void anOrderIsStuckOnlyAfterSomeTime() throws InterruptedException {
        assertFalse(service.getSaga(1L).stuck());

        Thread.sleep(5);
        assertTrue(new SagaHistoryService(orders, events, Duration.ofMillis(1)).getSaga(1L).stuck());
    }

    private void eventsAre(String... types) {
        when(events.findByOrderIdOrderByOccurredAtAscSavedAtAsc(1L)).thenReturn(Stream.of(types)
                .map(type -> new SagaEvent(type, 1L, "test", type, null, null, Instant.now())).toList());
    }
}
