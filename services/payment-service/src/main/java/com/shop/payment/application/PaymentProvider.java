package com.shop.payment.application;

import java.math.BigDecimal;

/**
 * What we need from a payment company. To use a real one, write a new class that implements
 * this interface. The rest of the application does not change.
 * Every method throws ProviderUnavailableException if the provider does not answer.
 */
public interface PaymentProvider {

    /** Prepares a payment and returns the address of the provider's payment page. */
    String createPayment(String reference, BigDecimal amount, String currency);

    ProviderStatus getStatus(String reference);

    /** Sends the full amount back. Calling it twice for one reference refunds only once. */
    void refund(String reference);

    /** Sends a part of the money back. Calling it twice for one refundReference refunds only once. */
    void refundPart(String reference, String refundReference, BigDecimal amount);
}
