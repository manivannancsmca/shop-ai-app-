package com.shop.payment.application;

/** The payment provider did not answer. The API returns 503 Service Unavailable. */
public class ProviderUnavailableException extends RuntimeException {

    public ProviderUnavailableException(Throwable cause) {
        super("The payment provider did not answer", cause);
    }
}
