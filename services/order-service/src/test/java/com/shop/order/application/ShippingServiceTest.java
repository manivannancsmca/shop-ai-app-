package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.Quote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ShippingServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderEventService events = mock(OrderEventService.class);
    private final ShippingService service = new ShippingService(orders, events);

    private Order order;

    @BeforeEach
    void aPaidOrder() {
        List<OrderItem> items = List.of(
                new OrderItem(1L, "LAP-1042", "Arulon Book 14", new BigDecimal("57990"), 1, false));
        DeliveryAddress address = new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");
        order = new Order(new Quote("customer-1", items, address, null, "INR", Instant.now().plusSeconds(900), null), "key-1");
        order.markStockReserved();
        order.confirm();
        when(orders.findById(1L)).thenReturn(Optional.of(order));
    }

    @Test
    void cancellingAPaidOrderStartsTheRefund() {
        service.cancel(1L);

        assertEquals(OrderStatus.REFUND_PENDING, order.getStatus());
        // payment-service listens for this event and sends the money back
        verify(events).saveEvent("OrderCancelled", order, "The shop cancelled your order.");
    }

    @Test
    void aShippedOrderCannotBeCancelled() {
        order.ship("Blue Dart", "BD-1001");

        assertThrows(BusinessRuleException.class, () -> service.cancel(1L));
        verify(events, never()).saveEvent(any(), any(), any());
    }
}
