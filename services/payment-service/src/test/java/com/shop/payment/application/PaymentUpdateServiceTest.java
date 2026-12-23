package com.shop.payment.application;

import com.shop.events.OrderEvent;
import com.shop.payment.domain.BusinessRuleException;
import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentUpdateServiceTest {

    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PaymentEventService events = mock(PaymentEventService.class);
    private final PaymentUpdateService service =
            new PaymentUpdateService(payments, mock(ProcessedEventRepository.class), events);

    private final Payment payment = new Payment(10001L, "customer-1", new BigDecimal("57990.0000"), "INR");

    @Test
    void sameResultTwiceSendsOnlyOneEvent() {
        paymentExists();

        service.saveResult(payment.getReference(), ProviderStatus.SUCCEEDED);
        service.saveResult(payment.getReference(), ProviderStatus.SUCCEEDED);

        assertEquals(PaymentStatus.SUCCEEDED, payment.getStatus());
        verify(events, times(1)).saveEvent("PaymentCompleted", payment);
    }

    @Test
    void paymentAfterCancellationIsRefunded() {
        paymentExists();
        service.orderCancelled(orderCancelled());

        service.saveResult(payment.getReference(), ProviderStatus.SUCCEEDED);

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
        verify(events, never()).saveEvent("PaymentCompleted", payment);
    }

    @Test
    void cancellingAPaidOrderStartsARefund() {
        paymentExists();
        service.saveResult(payment.getReference(), ProviderStatus.SUCCEEDED);

        service.orderCancelled(orderCancelled());

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
    }

    @Test
    void cancelledOrderCannotBePaidWhenItsEventArrivesFirst() {
        when(payments.findAndLockByOrderId(10001L)).thenReturn(Optional.empty());

        service.orderCancelled(orderCancelled());

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(payments).save(saved.capture());
        assertThrows(BusinessRuleException.class, () -> saved.getValue().start());
    }

    private void paymentExists() {
        when(payments.findAndLockByOrderId(10001L)).thenReturn(Optional.of(payment));
        when(payments.findAndLockByReference(any())).thenReturn(Optional.of(payment));
    }

    private OrderEvent orderCancelled() {
        return new OrderEvent("event-1", "OrderCancelled", Instant.now(), 10001L, "customer-1",
                new BigDecimal("57990.0000"), "INR", List.of(), "You cancelled the order.", null, null);
    }
}
