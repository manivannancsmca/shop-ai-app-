package com.shop.payment.application;

/** The message the provider sends us when a payment is finished. */
public record WebhookMessage(String eventId, String reference, ProviderStatus status) {
}
