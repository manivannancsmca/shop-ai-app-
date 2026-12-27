package com.shop.payment.application;

import java.math.BigDecimal;

/**
 * What we need from a payment company. RazorpayPaymentProvider is the real one, and HttpPaymentProvider
 * talks to our pretend one. The rest of the application does not know which one is used.
 * Every method throws ProviderUnavailableException if the provider does not answer.
 */
public interface PaymentProvider {

    /** Prepares a payment and returns where the customer pays. Calling it twice prepares only one payment. */
    PaymentPage createPayment(String reference, BigDecimal amount, String currency);

    ProviderStatus getStatus(String reference);

    /**
     * Sends the full amount back. Calling it twice for one reference refunds only once.
     *
     * @return false if the provider still works on it. Then call it again later
     */
    boolean refund(String reference);

    /**
     * Sends a part of the money back. Calling it twice for one refundReference refunds only once.
     *
     * @return false if the provider still works on it. Then call it again later
     */
    boolean refundPart(String reference, String refundReference, BigDecimal amount);
}
