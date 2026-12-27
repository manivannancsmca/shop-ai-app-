package com.shop.payment.application;

/**
 * Where the customer pays. One of the two is always null.
 *
 * @param url    the browser goes to this page of the provider
 * @param window the website opens the payment window of the provider on top of our page
 */
public record PaymentPage(String url, Window window) {

    /**
     * What the website needs to open the payment window. Nothing here is secret.
     *
     * @param amount in the smallest unit: 5799000 means 57990 rupees
     */
    public record Window(String keyId, String providerOrderId, long amount, String currency) {
    }

    public static PaymentPage at(String url) {
        return new PaymentPage(url, null);
    }

    public static PaymentPage in(Window window) {
        return new PaymentPage(null, window);
    }
}
