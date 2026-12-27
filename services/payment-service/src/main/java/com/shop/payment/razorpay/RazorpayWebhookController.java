package com.shop.payment.razorpay;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.shop.payment.application.InvalidSignatureException;
import com.shop.payment.application.PaymentProvider;
import com.shop.payment.application.PaymentUpdateService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Razorpay calls us when a customer has paid. It can only call an address on the internet, not localhost.
 * So on your own computer nothing comes here: the website and PaymentJob ask Razorpay for the result.
 */
@RestController
public class RazorpayWebhookController {

    private record Message(Payload payload) {
    }

    private record Payload(PaymentPart payment) {
    }

    private record PaymentPart(Entity entity) {
    }

    private record Entity(@JsonProperty("order_id") String orderId) {
    }

    private final RazorpaySettings settings;
    private final RazorpayOrderRepository repository;
    private final PaymentProvider paymentProvider;
    private final PaymentUpdateService paymentUpdateService;
    private final ObjectMapper objectMapper;

    public RazorpayWebhookController(RazorpaySettings settings, RazorpayOrderRepository repository,
                                     PaymentProvider paymentProvider, PaymentUpdateService paymentUpdateService,
                                     ObjectMapper objectMapper) {
        this.settings = settings;
        this.repository = repository;
        this.paymentProvider = paymentProvider;
        this.paymentUpdateService = paymentUpdateService;
        this.objectMapper = objectMapper;
    }

    /**
     * The message only tells us that something is new. We ask Razorpay for the result, so an old message,
     * a message that comes twice or two messages in the wrong order can do no harm.
     */
    // The body is a String, because the signature belongs to the exact text that was sent
    @PostMapping("/api/payments/webhooks/razorpay")
    public void receive(@RequestHeader("X-Razorpay-Signature") String signature, @RequestBody String body) {
        checkSignature(signature, body);
        Message message = objectMapper.readValue(body, Message.class);
        if (message.payload() == null || message.payload().payment() == null) {
            return; // not about a payment
        }
        String orderId = message.payload().payment().entity().orderId();
        if (orderId == null) {
            return;
        }
        // No row: the payment belongs to another shop with the same Razorpay account
        repository.findByRazorpayOrderId(orderId).ifPresent(order -> paymentUpdateService.saveResult(
                order.getReference(), paymentProvider.getStatus(order.getReference())));
    }

    private void checkSignature(String signature, String body) {
        if (settings.getWebhookSecret().isEmpty()) {
            throw new InvalidSignatureException("RAZORPAY_WEBHOOK_SECRET is not in infra\\.env");
        }
        byte[] expected = sign(body, settings.getWebhookSecret()).getBytes(StandardCharsets.UTF_8);
        // isEqual always takes the same time, so an attacker cannot guess the signature step by step
        if (!MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidSignatureException("wrong signature");
        }
    }

    static String sign(String body, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not calculate the signature", exception);
        }
    }
}
