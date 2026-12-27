package com.shop.payment.api;

import com.shop.payment.application.PaymentPage;

/**
 * One of the two is always null.
 *
 * @param paymentUrl    the browser sends the customer to this address
 * @param paymentWindow the browser opens the payment window of Razorpay with these values
 */
public record StartPaymentResponse(String paymentUrl, PaymentPage.Window paymentWindow) {

    public static StartPaymentResponse from(PaymentPage page) {
        return new StartPaymentResponse(page.url(), page.window());
    }
}
