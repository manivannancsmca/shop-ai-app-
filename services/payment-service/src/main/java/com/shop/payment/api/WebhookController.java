package com.shop.payment.api;

import com.shop.payment.application.PaymentUpdateService;
import com.shop.payment.application.WebhookMessage;
import com.shop.payment.application.WebhookSignature;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/** A webhook: the payment provider calls us when a payment is finished. */
@RestController
public class WebhookController {

    private final WebhookSignature webhookSignature;
    private final PaymentUpdateService paymentUpdateService;
    private final ObjectMapper objectMapper;

    public WebhookController(WebhookSignature webhookSignature, PaymentUpdateService paymentUpdateService,
                             ObjectMapper objectMapper) {
        this.webhookSignature = webhookSignature;
        this.paymentUpdateService = paymentUpdateService;
        this.objectMapper = objectMapper;
    }

    // The body is a String, because the signature belongs to the exact text that was sent
    @PostMapping("/api/payments/webhooks/sandbox")
    public void receive(@RequestHeader("X-Timestamp") String timestamp,
                        @RequestHeader("X-Signature") String signature,
                        @RequestBody String body) {
        webhookSignature.check(timestamp, body, signature);
        paymentUpdateService.webhookReceived(objectMapper.readValue(body, WebhookMessage.class));
    }
}
