package com.shop.order.application;

import com.shop.events.InventoryEvent;
import com.shop.events.PaymentEvent;
import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.Quote;
import com.shop.order.domain.SagaEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderSagaServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final ProcessedEventRepository processed = mock(ProcessedEventRepository.class);
    private final SagaEventRepository history = mock(SagaEventRepository.class);
    private final OrderEventService events = mock(OrderEventService.class);
    private final OrderSagaService service =
            new OrderSagaService(orders, mock(OrderReturnRepository.class), processed, history, events);

    private Order order;

    @BeforeEach
    void aNewOrder() {
        List<OrderItem> items = List.of(new OrderItem(1L, "BR-1", "Whole Wheat Bread", new BigDecimal("45"), 2, false));
        DeliveryAddress address = new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");
        order = new Order(new Quote("customer-1", items, address, null, "INR", Instant.now().plusSeconds(900), null), "key-1");
        when(orders.findById(1L)).thenReturn(Optional.of(order));
    }

    @Test
    void aPaymentConfirmsTheOrderAndIsInTheHistory() {
        service.paymentCompleted(payment("PaymentCompleted"));

        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertEquals("payment-service", savedEvent().getService());
    }

    @Test
    void aPaymentForACancelledOrderIsInTheHistoryWithAnExplanation() {
        order.cancel("You cancelled the order.");

        service.paymentCompleted(payment("PaymentCompleted"));

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertTrue(savedEvent().getNote().contains("already cancelled"));
    }

    @Test
    void aPaymentThatIsTooLateIsOnlyInTheHistory() {
        service.paidTooLate(payment("PaidTooLate"));

        assertEquals("PaidTooLate", savedEvent().getEventType());
        verify(orders, never()).findById(any());
    }

    @Test
    void anEventThatComesTwiceIsInTheHistoryOnce() {
        when(processed.existsById("event-1")).thenReturn(true);

        service.stockReleased(new InventoryEvent("event-1", "StockReleased", Instant.now(), 1L,
                new BigDecimal("90.0000"), "INR", null, "customer-1"));

        verify(history, never()).save(any());
    }

    private PaymentEvent payment(String type) {
        return new PaymentEvent("event-1", type, Instant.now(), 1L, new BigDecimal("90.0000"), "INR", "customer-1", null);
    }

    private SagaEvent savedEvent() {
        ArgumentCaptor<SagaEvent> event = ArgumentCaptor.forClass(SagaEvent.class);
        verify(history).save(event.capture());
        return event.getValue();
    }
}
