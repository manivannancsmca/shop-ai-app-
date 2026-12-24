package com.shop.payment.api;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.Refund;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminPaymentResponseTest {

    @Test
    void countsOnlyFinishedRefundsOfThisPayment() {
        Payment payment = payment(1L);
        Refund done = new Refund(payment, 10L, new BigDecimal("300"));
        done.markDone();
        Refund pending = new Refund(payment, 11L, new BigDecimal("200"));
        Refund ofAnotherPayment = new Refund(payment(2L), 12L, new BigDecimal("50"));
        ofAnotherPayment.markDone();

        AdminPaymentResponse response = AdminPaymentResponse.from(payment, List.of(done, pending, ofAnotherPayment));

        assertEquals(new BigDecimal("300"), response.refunded());
        assertEquals(2, response.refunds().size());
    }

    @Test
    void cancelledOrderIsRefundedCompletely() {
        Payment payment = payment(1L);
        payment.requestRefund();
        assertEquals(BigDecimal.ZERO, AdminPaymentResponse.from(payment, List.of()).refunded());

        payment.markRefunded();
        assertEquals(new BigDecimal("1000"), AdminPaymentResponse.from(payment, List.of()).refunded());
    }

    private Payment payment(Long id) {
        Payment payment = new Payment(id, "customer-1", new BigDecimal("1000"), "INR");
        ReflectionTestUtils.setField(payment, "id", id);
        return payment;
    }
}
