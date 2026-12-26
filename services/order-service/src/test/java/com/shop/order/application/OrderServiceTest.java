package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.DeliverySlot;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.Quote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** An order with a delivery time. */
class OrderServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 29);

    private final QuoteRepository quotes = mock(QuoteRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final DeliveryWindowRepository windows = mock(DeliveryWindowRepository.class);
    private final DeliveryService deliveries = mock(DeliveryService.class);
    private final OrderEventService events = mock(OrderEventService.class);
    private final OrderService service = new OrderService(quotes, orders, mock(CouponRepository.class),
            mock(CouponService.class), windows, deliveries, events);

    @BeforeEach
    void aQuoteWithADeliveryTime() {
        when(quotes.findAndLock("quote-1", "customer-1")).thenReturn(Optional.of(quote(new DeliverySlot(3L, DAY, 10, 13))));
        when(orders.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void itLocksTheTimeBeforeItReadsAnyOrder() {
        Order order = service.placeOrder("customer-1", "quote-1", "key-1");

        assertEquals("Tuesday, 29 December, 10 am to 1 pm", order.getDeliveryTime());
        InOrder inOrder = inOrder(windows, orders, deliveries);
        inOrder.verify(windows).findAndLock(3L);
        inOrder.verify(orders).findByQuoteId("quote-1");
        inOrder.verify(deliveries).check(eq(3L), eq(DAY), eq("600001"), any());
        inOrder.verify(orders).saveAndFlush(any());
    }

    @Test
    void thereIsNoOrderIfTheTimeIsFullNow() {
        when(deliveries.check(any(), any(), any(), any())).thenThrow(new BusinessRuleException("DELIVERY_TIME_FULL", "Full."));

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.placeOrder("customer-1", "quote-1", "key-1"));

        assertEquals("DELIVERY_TIME_FULL", error.getCode());
        verify(orders, never()).saveAndFlush(any());
        verifyNoInteractions(events);
    }

    /** The first click took the last place. The second click must not say "full". */
    @Test
    void theSecondClickGetsTheSameOrder() {
        Order first = new Order(quote(new DeliverySlot(3L, DAY, 10, 13)), "key-1");
        when(orders.findByQuoteId("quote-1")).thenReturn(Optional.of(first));

        assertSame(first, service.placeOrder("customer-1", "quote-1", "key-1"));
        verifyNoInteractions(deliveries);
    }

    @Test
    void theNormalDeliveryNeedsNoCheck() {
        when(quotes.findAndLock("quote-1", "customer-1")).thenReturn(Optional.of(quote(null)));

        service.placeOrder("customer-1", "quote-1", "key-1");

        verifyNoInteractions(windows, deliveries);
    }

    private static Quote quote(DeliverySlot delivery) {
        return new Quote("customer-1", List.of(new OrderItem(1L, "GRO-1", "Fresh Milk", new BigDecimal("190"), 1, false)),
                new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001"), delivery,
                "INR", Instant.now().plusSeconds(900), null);
    }
}
