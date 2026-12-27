package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentServiceTest {

    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PaymentUpdateService updates = mock(PaymentUpdateService.class);
    private final PaymentProvider provider = mock(PaymentProvider.class);
    private final PaymentService service = new PaymentService(payments, updates, provider);

    private final Payment payment = new Payment(10001L, "customer-1", new BigDecimal("250.0000"), "INR");

    @BeforeEach
    void paymentExists() {
        when(payments.findByOrderIdAndCustomerId(10001L, "customer-1")).thenReturn(Optional.of(payment));
    }

    @Test
    void savesWhatTheProviderSaysAndNotTheBrowser() {
        payment.start();
        when(provider.getStatus(payment.getReference())).thenReturn(ProviderStatus.PENDING);

        service.checkPayment("customer-1", 10001L);

        verify(updates).saveResult(payment.getReference(), ProviderStatus.PENDING);
    }

    @Test
    void checkWithoutAnAnswerIsNoError() {
        payment.start();
        when(provider.getStatus(payment.getReference())).thenThrow(new ProviderUnavailableException(null));

        assertEquals(PaymentStatus.STARTED, service.checkPayment("customer-1", 10001L).getStatus());
        verify(updates, never()).saveResult(any(), any());
    }

    @Test
    void doesNotAskBeforeTheCustomerStarted() {
        service.checkPayment("customer-1", 10001L);

        verifyNoInteractions(provider);
    }

    @Test
    void customerCannotCheckThePaymentOfSomebodyElse() {
        assertThrows(NotFoundException.class, () -> service.checkPayment("customer-2", 10001L));
        verifyNoInteractions(provider);
    }
}
