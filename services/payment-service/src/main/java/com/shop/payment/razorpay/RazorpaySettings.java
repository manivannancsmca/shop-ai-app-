package com.shop.payment.razorpay;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * The keys from infra\.env. Without keys, the shop uses the pretend provider.
 * Never write the key secret or the webhook secret to the log.
 */
@Component
public class RazorpaySettings {

    private static final Logger log = LoggerFactory.getLogger(RazorpaySettings.class);

    private final String url;
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;

    public RazorpaySettings(@Value("${payment.razorpay.url}") String url,
                            @Value("${payment.razorpay.key-id}") String keyId,
                            @Value("${payment.razorpay.key-secret}") String keySecret,
                            @Value("${payment.razorpay.webhook-secret}") String webhookSecret) {
        this.url = url;
        this.keyId = keyId.trim();
        this.keySecret = keySecret.trim();
        this.webhookSecret = webhookSecret.trim();

        if (this.keyId.isEmpty() != this.keySecret.isEmpty()) {
            throw new IllegalArgumentException(
                    "Razorpay needs both RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in infra\\.env. One of them is empty.");
        }
        if (!isOn()) {
            log.info("Payments: the pretend provider. There are no Razorpay keys in infra\\.env");
        } else if (this.keyId.startsWith("rzp_test_")) {
            log.info("Payments: Razorpay in TEST mode. No real money moves");
        } else {
            log.warn("Payments: Razorpay in LIVE mode. Customers pay with REAL money");
        }
    }

    public boolean isOn() {
        return !keyId.isEmpty();
    }

    public String getUrl() {
        return url;
    }

    public String getKeyId() {
        return keyId;
    }

    public String getKeySecret() {
        return keySecret;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }
}
