package com.shop.order.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderReturnTest {

    private final OrderReturn orderReturn = newReturn();

    @Test
    void theMoneyGoesBackOnlyAfterTheParcelArrived() {
        assertThrows(BusinessRuleException.class, orderReturn::receive); // nobody accepted it yet

        orderReturn.accept();
        assertThrows(BusinessRuleException.class, orderReturn::markRefunded);

        orderReturn.receive();
        orderReturn.markRefunded();
        assertEquals(ReturnStatus.REFUNDED, orderReturn.getStatus());
        assertThrows(BusinessRuleException.class, orderReturn::markRefunded); // never twice
    }

    @Test
    void anAcceptedReturnCanStillBeRefused() {
        orderReturn.accept();

        orderReturn.refuse("The screen is broken.");

        assertEquals(ReturnStatus.REFUSED, orderReturn.getStatus());
        assertEquals("The screen is broken.", orderReturn.getAnswer());
    }

    @Test
    void aRefusedReturnIsFinal() {
        orderReturn.refuse("The box was opened.");

        assertThrows(BusinessRuleException.class, orderReturn::accept);
        assertThrows(BusinessRuleException.class, orderReturn::receive);
    }

    @Test
    void afterTheParcelArrivedItIsTooLateToRefuse() {
        orderReturn.accept();
        orderReturn.receive();

        assertThrows(BusinessRuleException.class, () -> orderReturn.refuse("Changed my mind"));
    }

    @Test
    void theCustomerCanCancelUntilTheParcelArrived() {
        orderReturn.checkCanBeCancelled();
        orderReturn.accept();
        orderReturn.checkCanBeCancelled();

        orderReturn.receive();
        assertThrows(BusinessRuleException.class, orderReturn::checkCanBeCancelled);
    }

    @Test
    void theCustomerCanSendTheParcelAfterWeAccepted() {
        assertThrows(BusinessRuleException.class, () -> orderReturn.markSent("Blue Dart", "BD-1"));

        orderReturn.accept();
        orderReturn.markSent("Blue Dart", "BD-1");
        orderReturn.markSent("Blue Dart", "BD-2"); // the first number was wrong
        assertEquals("BD-2", orderReturn.getTrackingNumber());
        assertEquals(ReturnStatus.ACCEPTED, orderReturn.getStatus());

        orderReturn.receive();
        assertThrows(BusinessRuleException.class, () -> orderReturn.markSent("Blue Dart", "BD-3"));
    }

    @Test
    void aSentParcelCannotBeCancelled() {
        orderReturn.accept();
        orderReturn.markSent("Blue Dart", "BD-1");

        BusinessRuleException problem = assertThrows(BusinessRuleException.class, orderReturn::checkCanBeCancelled);
        assertEquals("PARCEL_ALREADY_SENT", problem.getCode());
    }

    private OrderReturn newReturn() {
        OrderItem item = new OrderItem(2L, "CHG-2001", "Pebble 65 W charger", new BigDecimal("2199"), 2, false);
        DeliveryAddress address = new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");
        Quote quote = new Quote("customer-1", List.of(item), address, "INR", Instant.now().plusSeconds(900), null);
        return new OrderReturn(new Order(quote, "key-1"), item, 2, "Too slow");
    }
}
