package com.shop.payment.razorpay;

import com.shop.payment.application.PaymentPage;
import com.shop.payment.application.PaymentProvider;
import com.shop.payment.application.ProviderStatus;
import com.shop.payment.razorpay.RazorpayClient.Order;
import com.shop.payment.razorpay.RazorpayClient.Payment;
import com.shop.payment.razorpay.RazorpayClient.Refund;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RazorpayPaymentProviderTest {

    private static final Order ORDER = new Order("order_1");
    private static final BigDecimal PRICE = new BigDecimal("57990.5000");

    private final RazorpayClient razorpay = mock(RazorpayClient.class);
    private final RazorpayOrderRepository repository = mock(RazorpayOrderRepository.class);
    private final PaymentProvider pretendProvider = mock(PaymentProvider.class);
    private final RazorpayPaymentProvider provider =
            new RazorpayPaymentProvider(razorpay, repository, "rzp_test_key", pretendProvider);

    @Test
    void makesAnOrderInPaise() {
        when(repository.findById("ref-1")).thenReturn(Optional.empty()).thenReturn(stored());
        when(razorpay.createOrder(5799050, "INR", "ref-1")).thenReturn(ORDER);

        PaymentPage page = provider.createPayment("ref-1", PRICE, "INR");

        assertEquals(new PaymentPage.Window("rzp_test_key", "order_1", 5799050, "INR"), page.window());
        verify(repository).save(any(RazorpayOrder.class));
    }

    @Test
    void secondClickUsesTheSameOrder() {
        when(repository.findById("ref-1")).thenReturn(stored());

        assertEquals("order_1", provider.createPayment("ref-1", PRICE, "INR").window().providerOrderId());

        verifyNoInteractions(razorpay);
    }

    @Test
    void twoClicksAtTheSameMomentGiveTheSameOrder() {
        when(repository.findById("ref-1")).thenReturn(Optional.empty()).thenReturn(stored());
        when(razorpay.createOrder(5799050, "INR", "ref-1")).thenReturn(new Order("order_2"));
        when(repository.save(any(RazorpayOrder.class))).thenThrow(new DataIntegrityViolationException("order_1 is there"));

        assertEquals("order_1", provider.createPayment("ref-1", PRICE, "INR").window().providerOrderId());
    }

    @Test
    void neverRoundsMoney() {
        assertThrows(ArithmeticException.class, () -> RazorpayPaymentProvider.toPaise(new BigDecimal("10.005")));
    }

    @Test
    void aFailedTryIsNotTheEnd() {
        paymentsAre(payment("failed"));
        assertEquals(ProviderStatus.PENDING, provider.getStatus("ref-1"));

        paymentsAre(payment("failed"), payment("captured"));
        assertEquals(ProviderStatus.SUCCEEDED, provider.getStatus("ref-1"));
    }

    @Test
    void takesTheMoneyThatTheBankReserved() {
        Payment reserved = payment("authorized");
        paymentsAre(payment("failed"), reserved);

        assertEquals(ProviderStatus.SUCCEEDED, provider.getStatus("ref-1"));

        verify(razorpay).capture(reserved);
    }

    @Test
    void refundIsDoneWhenRazorpayHasProcessedIt() {
        paymentsAre(payment("captured"));
        when(razorpay.createRefund("pay_1", 5799050, "ref-1")).thenReturn(refund("ref-1", "pending"));
        assertFalse(provider.refund("ref-1"));

        // The next time the refund is there already, so we do not send the money again
        when(razorpay.getRefunds("pay_1")).thenReturn(List.of(refund("ref-1", "processed")));
        assertTrue(provider.refund("ref-1"));

        verify(razorpay).createRefund("pay_1", 5799050, "ref-1"); // only once
    }

    @Test
    void twoReturnsOfOneOrderAreTwoRefunds() {
        paymentsAre(payment("captured"));
        when(razorpay.getRefunds("pay_1")).thenReturn(List.of(refund("return-1", "processed")));
        when(razorpay.createRefund("pay_1", 25000, "return-2")).thenReturn(refund("return-2", "processed"));

        assertTrue(provider.refundPart("ref-1", "return-2", new BigDecimal("250.0000")));
    }

    @Test
    void refundInTheDashboardCountsToo() {
        paymentsAre(payment("refunded"));

        assertTrue(provider.refund("ref-1"));

        verify(razorpay, never()).createRefund(anyString(), anyLong(), anyString());
    }

    @Test
    void failedRefundIsNeverCalledDone() {
        paymentsAre(payment("captured"));
        when(razorpay.getRefunds("pay_1")).thenReturn(List.of(refund("ref-1", "failed")));

        assertThrows(IllegalStateException.class, () -> provider.refund("ref-1"));
    }

    @Test
    void oldTestPaymentsStayAtThePretendProvider() {
        when(repository.findById("old")).thenReturn(Optional.empty());
        when(pretendProvider.refund("old")).thenReturn(true);

        assertTrue(provider.refund("old"));

        verifyNoInteractions(razorpay);
    }

    private void paymentsAre(Payment... payments) {
        when(repository.findById("ref-1")).thenReturn(stored());
        when(razorpay.getPayments("order_1")).thenReturn(List.of(payments));
    }

    private Optional<RazorpayOrder> stored() {
        return Optional.of(new RazorpayOrder("ref-1", "order_1"));
    }

    private Payment payment(String status) {
        return new Payment("pay_1", 5799050, "INR", status);
    }

    private Refund refund(String receipt, String status) {
        return new Refund("rfnd_1", 5799050, receipt, status);
    }
}
