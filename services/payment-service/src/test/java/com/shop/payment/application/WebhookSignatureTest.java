package com.shop.payment.application;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WebhookSignatureTest {

    private final WebhookSignature signature = new WebhookSignature("a-secret-only-for-this-test");
    private final String now = String.valueOf(Instant.now().getEpochSecond());

    @Test
    void acceptsAMessageFromTheProvider() {
        assertDoesNotThrow(() -> signature.check(now, "paid", signature.sign(now, "paid")));
    }

    @Test
    void refusesAChangedMessage() {
        String signed = signature.sign(now, "failed");

        assertThrows(InvalidSignatureException.class, () -> signature.check(now, "paid", signed));
    }

    @Test
    void refusesAnOldMessage() {
        String tenMinutesAgo = String.valueOf(Instant.now().minusSeconds(600).getEpochSecond());
        String signed = signature.sign(tenMinutesAgo, "paid");

        assertThrows(InvalidSignatureException.class, () -> signature.check(tenMinutesAgo, "paid", signed));
    }
}
