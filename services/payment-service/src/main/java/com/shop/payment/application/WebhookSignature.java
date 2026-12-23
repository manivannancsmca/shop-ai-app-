package com.shop.payment.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Anyone on the internet can call our webhook address and say "order 10001 is paid".
 * So the provider signs each message with a secret that only the provider and we know.
 */
@Component
public class WebhookSignature {

    private static final Duration MAX_AGE = Duration.ofMinutes(5);

    private final String secret;

    public WebhookSignature(@Value("${payment.webhook-secret}") String secret) {
        if (secret.length() < 16) {
            throw new IllegalArgumentException("PAYMENT_WEBHOOK_SECRET must have at least 16 characters");
        }
        this.secret = secret;
    }

    public String sign(String timestamp, String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signature = mac.doFinal((timestamp + "." + body).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(signature);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not calculate the signature", exception);
        }
    }

    /** Throws InvalidSignatureException if the message is not from the provider, or is too old. */
    public void check(String timestamp, String body, String signature) {
        byte[] expected = sign(timestamp, body).getBytes(StandardCharsets.UTF_8);
        byte[] received = signature.getBytes(StandardCharsets.UTF_8);
        // isEqual always takes the same time, so an attacker cannot guess the signature step by step
        if (!MessageDigest.isEqual(expected, received)) {
            throw new InvalidSignatureException("wrong signature");
        }
        // Stops somebody from recording a real message and sending it again much later
        Instant sentAt = Instant.ofEpochSecond(Long.parseLong(timestamp));
        if (Duration.between(sentAt, Instant.now()).abs().compareTo(MAX_AGE) > 0) {
            throw new InvalidSignatureException("the message is too old");
        }
    }
}
