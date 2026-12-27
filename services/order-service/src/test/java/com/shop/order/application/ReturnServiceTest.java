package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.Quote;
import com.shop.order.domain.ReturnStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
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

class ReturnServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderReturnRepository returns = mock(OrderReturnRepository.class);
    private final OrderEventService events = mock(OrderEventService.class);
    private final ReturnService service = new ReturnService(orders, returns, events, Duration.ofDays(10));

    private Order order;

    @BeforeEach
    void aShippedOrderWithTwoChargers() {
        List<OrderItem> items = List.of(
                new OrderItem(1L, "LAP-1042", "Arulon Book 14", new BigDecimal("57990"), 1, false),
                new OrderItem(2L, "CHG-2001", "Pebble 65 W charger", new BigDecimal("2199"), 2, false));
        DeliveryAddress address = new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");
        order = new Order(new Quote("customer-1", items, address, null, "INR", Instant.now().plusSeconds(900), null), "key-1");
        order.markStockReserved();
        order.confirm();
        order.ship("Blue Dart", "BD-1");
        when(orders.findByIdAndCustomerId(1L, "customer-1")).thenReturn(Optional.of(order));
        when(returns.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void theCustomerGetsThePriceOfTheReturnedPieces() {
        order.markDelivered();

        OrderReturn orderReturn = service.requestReturn("customer-1", 1L, 2L, 1, "Too slow");

        assertEquals(new BigDecimal("2199"), orderReturn.getRefundAmount());
        assertEquals(ReturnStatus.REQUESTED, orderReturn.getStatus());
        assertEquals(OrderStatus.DELIVERED, order.getStatus()); // the customer keeps the laptop
        verify(events).saveReturnEvent("ReturnRequested", orderReturn);
    }

    @Test
    void theCustomerSeesOnlyTheirOwnReturns() {
        order.markDelivered();
        OrderReturn orderReturn = service.requestReturn("customer-1", 1L, 2L, 1, "Too slow");
        when(returns.findTop10ByCustomerIdOrderByIdDesc("customer-1")).thenReturn(List.of(orderReturn));

        assertEquals(List.of(orderReturn), service.listLastReturns("customer-1"));
        assertEquals(List.of(), service.listLastReturns("customer-2"));
    }

    @Test
    void aCancelledReturnIsDeletedAndTheOthersAreTold() {
        order.markDelivered();
        OrderReturn orderReturn = service.requestReturn("customer-1", 1L, 2L, 1, "Too slow");
        when(returns.findByIdAndOrderIdAndCustomerId(5L, 1L, "customer-1")).thenReturn(Optional.of(orderReturn));

        service.cancelReturn("customer-1", 1L, 5L);

        verify(events).saveReturnEvent("ReturnCancelled", orderReturn);
        verify(returns).delete(orderReturn);
    }

    @Test
    void nobodyCanCancelTheReturnOfSomebodyElse() {
        assertThrows(NotFoundException.class, () -> service.cancelReturn("customer-2", 1L, 5L));
        verify(returns, never()).delete(any(OrderReturn.class));
    }

    @Test
    void theParcelIsSavedWithoutSpacesAndTheOthersAreTold() {
        order.markDelivered();
        OrderReturn orderReturn = service.requestReturn("customer-1", 1L, 2L, 1, "Too slow");
        orderReturn.accept();
        when(returns.findByIdAndOrderIdAndCustomerId(5L, 1L, "customer-1")).thenReturn(Optional.of(orderReturn));

        service.markSent("customer-1", 1L, 5L, "Blue Dart", " BD-7 ");

        assertEquals("BD-7", orderReturn.getTrackingNumber());
        verify(events).saveReturnEvent("ReturnSent", orderReturn);
    }

    @Test
    void onlyADeliveredProductCanBeReturned() {
        assertProblem("NOT_DELIVERED", 2L, 1);
    }

    @Test
    void afterTheLastDayItIsTooLate() {
        order.markDelivered();
        ReturnService strictService = new ReturnService(orders, returns, events, Duration.ofDays(-1));

        BusinessRuleException problem = assertThrows(BusinessRuleException.class,
                () -> strictService.requestReturn("customer-1", 1L, 2L, 1, "Too slow"));
        assertEquals("RETURN_TOO_LATE", problem.getCode());
    }

    @Test
    void aProductCanBeReturnedOnlyOnce() {
        order.markDelivered();
        when(returns.existsByOrderIdAndProductId(1L, 2L)).thenReturn(true);

        assertProblem("ALREADY_RETURNED", 2L, 1);
    }

    @Test
    void theCustomerCannotReturnMoreThanTheyBought() {
        order.markDelivered();

        assertProblem("TOO_MANY_ITEMS", 2L, 3);
    }

    @Test
    void aProductOfAnotherOrderIsNotFound() {
        order.markDelivered();

        assertThrows(NotFoundException.class, () -> service.requestReturn("customer-1", 1L, 99L, 1, "Too slow"));
    }

    private void assertProblem(String code, Long productId, int quantity) {
        BusinessRuleException problem = assertThrows(BusinessRuleException.class,
                () -> service.requestReturn("customer-1", 1L, productId, quantity, "Too slow"));
        assertEquals(code, problem.getCode());
        verify(events, never()).saveReturnEvent(any(), any());
    }
}
