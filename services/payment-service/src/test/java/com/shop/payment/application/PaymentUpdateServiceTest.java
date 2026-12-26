package com.shop.payment.application;

import com.shop.events.OrderEvent;
import com.shop.payment.domain.BusinessRuleException;
import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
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
    private final RefundRepository refunds = mock(RefundRepository.class);
    private final PaymentEventService events = mock(PaymentEventService.class);
    private final PaymentUpdateService service =
            new PaymentUpdateService(payments, refunds, mock(ProcessedEventRepository.class), events);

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
        service.saveResult(payment.getReference(), ProviderStatus.SUCCEEDED); // the same result again

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
        verify(events, times(1)).saveEvent("PaidTooLate", payment);
        verify(events, never()).saveEvent("PaymentCompleted", payment);
    }

    @Test
    void cancellingAPaidOrderStartsARefund() {
        paymentExists();
        service.saveResult(payment.getReference(), ProviderStatus.SUCCEEDED);

        service.orderCancelled(orderCancelled());

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
        verify(events, never()).saveEvent("PaidTooLate", payment); // this is normal, so no alert
    }

    @Test
    void cancelledOrderCannotBePaidWhenItsEventArrivesFirst() {
        when(payments.findAndLockByOrderId(10001L)).thenReturn(Optional.empty());

        service.orderCancelled(orderCancelled());

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(payments).save(saved.capture());
        assertThrows(BusinessRuleException.class, () -> saved.getValue().start());
    }

    @Test
    void aReturnRefundsOnlyAPartOfThePayment() {
        paymentExists();
        payment.succeed();

        service.returnReceived(returnReceived("7990.0000"));

        ArgumentCaptor<Refund> saved = ArgumentCaptor.forClass(Refund.class);
        verify(refunds).save(saved.capture());
        assertEquals(new BigDecimal("7990.0000"), saved.getValue().getAmount());
        assertEquals(PaymentStatus.SUCCEEDED, payment.getStatus());
    }

    @Test
    void allRefundsTogetherAreNeverMoreThanThePayment() {
        paymentExists();
        payment.succeed();
        when(refunds.findByPaymentId(any())).thenReturn(List.of(new Refund(payment, 4L, new BigDecimal("50000.0000"))));

        assertThrows(BusinessRuleException.class, () -> service.returnReceived(returnReceived("7990.0001")));

        verify(refunds, never()).save(any());
        service.returnReceived(returnReceived("7990.0000")); // together exactly the full amount
        verify(refunds).save(any());
    }

    private void paymentExists() {
        when(payments.findAndLockByOrderId(10001L)).thenReturn(Optional.of(payment));
        when(payments.findAndLockByReference(any())).thenReturn(Optional.of(payment));
    }

    private OrderEvent orderCancelled() {
        return new OrderEvent("event-1", "OrderCancelled", Instant.now(), 10001L, "customer-1",
                new BigDecimal("57990.0000"), "INR", List.of(), "You cancelled the order.", null, null, null, 0, null);
    }

    private OrderEvent returnReceived(String amount) {
        return new OrderEvent("event-2", "ReturnReceived", Instant.now(), 10001L, "customer-1",
                new BigDecimal(amount), "INR", List.of(), null, null, null, 5L, 0, null);
    }
}
