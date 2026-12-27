package com.shop.payment.razorpay;

import com.shop.payment.application.PaymentPage;
import com.shop.payment.application.PaymentProvider;
import com.shop.payment.application.ProviderStatus;
import com.shop.payment.razorpay.RazorpayClient.Payment;
import com.shop.payment.razorpay.RazorpayClient.Refund;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Real payments with Razorpay. We make an order there, and the website opens Razorpay's payment window
 * for it. An order can be paid only once, so the customer can never pay twice.
 */
public class RazorpayPaymentProvider implements PaymentProvider {

    private static final Logger log = LoggerFactory.getLogger(RazorpayPaymentProvider.class);

    private final RazorpayClient razorpay;
    private final RazorpayOrderRepository repository;
    private final String keyId;
    private final PaymentProvider pretendProvider;

    /** @param pretendProvider for the payments that were made before we had the Razorpay keys */
    public RazorpayPaymentProvider(RazorpayClient razorpay, RazorpayOrderRepository repository, String keyId,
                                   PaymentProvider pretendProvider) {
        this.razorpay = razorpay;
        this.repository = repository;
        this.keyId = keyId;
        this.pretendProvider = pretendProvider;
    }

    /**
     * Two clicks at the same moment, or a lost answer: then Razorpay has two orders for one payment. But the customer
     * only sees the order that is in our table, and there is only one. Nobody can pay the other one.
     */
    @Override
    public PaymentPage createPayment(String reference, BigDecimal amount, String currency) {
        long paise = toPaise(amount);
        String orderId = findOrderId(reference)
                .orElseGet(() -> save(reference, razorpay.createOrder(paise, currency, reference).id()));
        return PaymentPage.in(new PaymentPage.Window(keyId, orderId, paise, currency));
    }

    private String save(String reference, String orderId) {
        try {
            repository.save(new RazorpayOrder(reference, orderId));
        } catch (DataIntegrityViolationException exception) {
            log.info("Payment {}: another click was faster", reference);
        }
        return findOrderId(reference).orElseThrow(); // always the one that is in the table
    }

    /** A failed try is not the end: the customer can use another card. So the answer is never FAILED. */
    @Override
    public ProviderStatus getStatus(String reference) {
        Optional<String> orderId = findOrderId(reference);
        if (orderId.isEmpty()) {
            return pretendProvider.getStatus(reference);
        }
        List<Payment> payments = razorpay.getPayments(orderId.get());
        if (find(payments, "captured").isPresent()) {
            return ProviderStatus.SUCCEEDED;
        }
        if (find(payments, "refunded").isPresent()) {
            return ProviderStatus.REFUNDED;
        }
        Optional<Payment> reserved = find(payments, "authorized");
        if (reserved.isPresent()) {
            razorpay.capture(reserved.get());
            return ProviderStatus.SUCCEEDED;
        }
        return ProviderStatus.PENDING;
    }

    @Override
    public boolean refund(String reference) {
        Optional<String> orderId = findOrderId(reference);
        if (orderId.isEmpty()) {
            return pretendProvider.refund(reference);
        }
        Payment payment = findPaid(orderId.get());
        return sendBack(payment, reference, payment.amount());
    }

    @Override
    public boolean refundPart(String reference, String refundReference, BigDecimal amount) {
        Optional<String> orderId = findOrderId(reference);
        if (orderId.isEmpty()) {
            return pretendProvider.refundPart(reference, refundReference, amount);
        }
        return sendBack(findPaid(orderId.get()), refundReference, toPaise(amount));
    }

    /** First we look for the refund, because the last call can have worked without an answer. */
    private boolean sendBack(Payment payment, String receipt, long paise) {
        Optional<Refund> earlier = razorpay.getRefunds(payment.id()).stream()
                .filter(old -> receipt.equals(old.receipt()))
                .findFirst();
        if (earlier.isEmpty() && payment.status().equals("refunded")) {
            return true; // somebody sent all the money back in the Razorpay dashboard
        }
        Refund refund = earlier.orElseGet(() -> razorpay.createRefund(payment.id(), paise, receipt));
        if ("failed".equals(refund.status())) {
            throw new IllegalStateException("Razorpay could not send the refund " + refund.id()
                    + " back. Look at it in the Razorpay dashboard.");
        }
        return "processed".equals(refund.status());
    }

    private Payment findPaid(String orderId) {
        List<Payment> payments = razorpay.getPayments(orderId);
        return find(payments, "captured").or(() -> find(payments, "refunded"))
                .orElseThrow(() -> new IllegalStateException("The Razorpay order " + orderId + " is not paid."));
    }

    private Optional<Payment> find(List<Payment> payments, String status) {
        return payments.stream().filter(payment -> status.equals(payment.status())).findFirst();
    }

    private Optional<String> findOrderId(String reference) {
        return repository.findById(reference).map(RazorpayOrder::getRazorpayOrderId);
    }

    /** 57990.0000 rupees are 5799000 paise. Throws an exception if there is a part of a paisa: we never round money. */
    static long toPaise(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }
}
