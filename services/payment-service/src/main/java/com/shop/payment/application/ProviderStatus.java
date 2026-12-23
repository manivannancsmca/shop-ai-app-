package com.shop.payment.application;

/** The state of a payment at the provider. */
public enum ProviderStatus {
    PENDING, // the customer did not finish yet
    SUCCEEDED,
    FAILED,
    REFUNDED
}
