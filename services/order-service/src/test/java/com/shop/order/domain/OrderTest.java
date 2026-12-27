package com.shop.order.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderTest {

    @Test
    void newOrderIsPlacedWithTheQuotedTotal() {
        Order order = newOrder();

        assertEquals(OrderStatus.PLACED, order.getStatus());
        assertEquals(new BigDecimal("62388"), order.getTotal()); // 57990 + 2 * 2199
    }

    @Test
    void historyRemembersEveryStep() {
        Order order = newOrder();
        order.markStockReserved();
        order.cancel("You cancelled the order.");

        List<OrderStatus> steps = order.getHistory().stream().map(StatusChange::status).toList();
        assertEquals(List.of(OrderStatus.PLACED, OrderStatus.STOCK_RESERVED, OrderStatus.CANCELLED), steps);
    }

    @Test
    void cancelledOrderCannotContinue() {
        Order order = newOrder();
        order.cancel("Not enough stock.");

        assertThrows(BusinessRuleException.class, order::markStockReserved);
        assertThrows(BusinessRuleException.class, () -> order.cancel("Again"));
    }

    @Test
    void paidOrderIsRefundedWhenCancelled() {
        Order order = newOrder();
        order.markStockReserved();
        order.confirm();

        order.cancel("You cancelled the order.");
        assertEquals(OrderStatus.REFUND_PENDING, order.getStatus());

        order.markRefunded();
        assertEquals(OrderStatus.REFUNDED, order.getStatus());
    }

    @Test
    void cancelledOrderStaysCancelledAfterALatePaymentIsRefunded() {
        Order order = newOrder();
        order.cancel("We did not receive a payment in time.");

        order.markRefunded();

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void shippedOrderCannotBeCancelled() {
        Order order = newOrder();
        order.markStockReserved();
        order.confirm();
        order.ship("Blue Dart", "BD-1");

        assertThrows(BusinessRuleException.class, () -> order.cancel("You cancelled the order."));

        order.markDelivered();
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    @Test
    void packedOrderCanBeShipped() {
        Order order = newOrder();
        order.markStockReserved();
        order.confirm();

        order.pack();
        assertEquals(OrderStatus.PACKED, order.getStatus());
        assertThrows(BusinessRuleException.class, order::pack);

        order.ship("Blue Dart", "BD-1");
        assertEquals(OrderStatus.SHIPPED, order.getStatus());
    }

    @Test
    void packedOrderIsRefundedWhenCancelled() {
        Order order = newOrder();
        order.markStockReserved();
        order.confirm();
        order.pack();

        order.cancel("You cancelled the order.");

        assertEquals(OrderStatus.REFUND_PENDING, order.getStatus());
    }

    @Test
    void unpaidOrderCannotBePackedOrShipped() {
        Order order = newOrder();
        order.markStockReserved();

        assertThrows(BusinessRuleException.class, order::pack);
        assertThrows(BusinessRuleException.class, () -> order.ship("Blue Dart", "BD-1"));
    }

    private Order newOrder() {
        List<OrderItem> items = List.of(
                new OrderItem(1L, "LAP-1042", "Arulon Book 14", new BigDecimal("57990"), 1, false),
                new OrderItem(2L, "CHG-2001", "Pebble 65 W charger", new BigDecimal("2199"), 2, false));
        DeliveryAddress address = new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");
        Quote quote = new Quote("customer-1", items, address, null, "INR", Instant.now().plusSeconds(900), null);
        return new Order(quote, "key-1");
    }
}
