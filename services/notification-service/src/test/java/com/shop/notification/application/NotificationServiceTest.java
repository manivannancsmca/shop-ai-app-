package com.shop.notification.application;

import com.shop.events.CustomerEvent;
import com.shop.events.OrderEvent;
import com.shop.events.WishlistEvent;
import com.shop.notification.domain.Email;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final EmailRepository emails = mock(EmailRepository.class);
    private final ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
    private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
    private final NotificationService service = new NotificationService(notifications, emails, processedEvents, publisher);

    @Test
    void aLowerPriceShowsTheNewAndTheOldPrice() {
        service.priceDropped(new WishlistEvent("event-9", "PriceDropped", Instant.now(), "customer-1", 1L, "Apples",
                new BigDecimal("120.0000"), new BigDecimal("99.5000"), "INR"));

        ArgumentCaptor<Email> saved = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(saved.capture());
        assertEquals("Apples is cheaper now", saved.getValue().getSubject());
        assertTrue(saved.getValue().getText().startsWith("It costs INR 99.50 instead of INR 120.00."));
    }

    @Test
    void shippedOrderCreatesAMessageAndAnEmailWithTheTrackingNumber() {
        service.orderChanged(event("OrderShipped"));

        ArgumentCaptor<Email> saved = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(saved.capture());
        verify(notifications).save(any());
        assertEquals("Your order KD-10001 is on its way", saved.getValue().getSubject());
        assertEquals("It was sent with Blue Dart. The tracking number is BD-1.", saved.getValue().getText());
    }

    @Test
    void theEmailTellsTheChosenDeliveryTime() {
        OrderEvent event = event("OrderConfirmed");
        event.setDeliveryTime("Tuesday, 29 December, 10 am to 1 pm");

        service.orderChanged(event);

        ArgumentCaptor<Email> saved = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(saved.capture());
        assertEquals("We received your payment and are packing your order. "
                + "Your delivery time is Tuesday, 29 December, 10 am to 1 pm.", saved.getValue().getText());
    }

    @Test
    void acceptedReturnTellsTheReturnNumberAndTheMoney() {
        service.orderChanged(event("ReturnAccepted"));

        ArgumentCaptor<Email> saved = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(saved.capture());
        assertEquals("You can send the product from order KD-10001 back", saved.getValue().getSubject());
        assertEquals("Write the return number R-5 on the box and give it to the courier. You do not pay for the parcel. "
                + "If you have a tracking number, write it on the page of your order. "
                + "When the product is here, we send you INR 60189.00 back.", saved.getValue().getText());
    }

    @Test
    void cancelledReturnTellsToKeepTheProduct() {
        service.orderChanged(event("ReturnCancelled"));

        ArgumentCaptor<Email> saved = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(saved.capture());
        assertEquals("You cancelled the return for order KD-10001", saved.getValue().getSubject());
    }

    @Test
    void packedOrderGoesToTheOpenPagesToo() {
        service.orderChanged(event("OrderPacked"));

        verify(emails).save(any());
        verify(publisher).publishEvent(new MessageSaved("customer-1", 10001L, "Your order KD-10001 is packed",
                "We send it soon. Then you get the tracking number."));
    }

    @Test
    void sameEventTwiceCreatesOnlyOneMessage() {
        when(processedEvents.existsById("event-1")).thenReturn(true);

        service.orderChanged(event("OrderShipped"));

        verify(emails, never()).save(any());
        verify(notifications, never()).save(any());
        verify(publisher, never()).publishEvent(any());
    }

    @Test
    void newPasswordCreatesAMessageAndAnEmail() {
        service.passwordChanged(new CustomerEvent("event-2", "PasswordChanged", Instant.now(), "customer-1"));

        ArgumentCaptor<Email> saved = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(saved.capture());
        verify(notifications).save(any());
        assertEquals("Your password was changed", saved.getValue().getSubject());
    }

    @Test
    void newEmailAddressWarnsTheCustomer() {
        service.emailChangeRequested(new CustomerEvent("event-3", "EmailChangeRequested", Instant.now(), "customer-1"));

        ArgumentCaptor<Email> saved = ArgumentCaptor.forClass(Email.class);
        verify(emails).save(saved.capture());
        verify(notifications).save(any());
        assertEquals("Somebody wants to change your email address", saved.getValue().getSubject());
    }

    @Test
    void unknownEventIsIgnored() {
        service.orderChanged(event("OrderPainted"));

        verify(emails, never()).save(any());
    }

    private OrderEvent event(String eventType) {
        return new OrderEvent("event-1", eventType, Instant.now(), 10001L, "customer-1",
                new BigDecimal("60189.0000"), "INR", List.of(), "The box was opened.", "Blue Dart", "BD-1", 5L, 0, null);
    }
}
