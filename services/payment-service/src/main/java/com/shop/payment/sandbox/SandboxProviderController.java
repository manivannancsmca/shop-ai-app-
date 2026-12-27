package com.shop.payment.sandbox;

import com.shop.payment.application.NotFoundException;
import com.shop.payment.application.ProviderStatus;
import com.shop.payment.application.WebhookMessage;
import com.shop.payment.application.WebhookSignature;
import com.shop.payment.domain.BusinessRuleException;
import com.shop.payment.razorpay.RazorpaySettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * A PRETEND payment company, only for development. No real money moves.
 * The rest of the application talks to it over HTTP, as it would to a real company.
 * Before production: delete this package, sandbox-pay.html and the tables that start with sandbox_.
 */
@RestController
@RequestMapping("/sandbox/payments")
public class SandboxProviderController {

    private static final Logger log = LoggerFactory.getLogger(SandboxProviderController.class);
    private static final String OUR_ADDRESS = "http://localhost:8106";

    public record CreateRequest(String reference, BigDecimal amount, String currency) {
    }

    public record RefundPartRequest(String refundReference, BigDecimal amount) {
    }

    private final SandboxPaymentRepository repository;
    private final SandboxRefundRepository refundRepository;
    private final WebhookSignature webhookSignature;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final RazorpaySettings razorpaySettings;

    public SandboxProviderController(SandboxPaymentRepository repository, SandboxRefundRepository refundRepository,
                                     WebhookSignature webhookSignature, ObjectMapper objectMapper, RestClient.Builder builder,
                                     RazorpaySettings razorpaySettings) {
        this.repository = repository;
        this.refundRepository = refundRepository;
        this.webhookSignature = webhookSignature;
        this.objectMapper = objectMapper;
        this.razorpaySettings = razorpaySettings;
        this.restClient = builder.baseUrl(OUR_ADDRESS).build();
    }

    /** The shop prepares a payment. The same reference always means the same payment. */
    @PostMapping
    public Map<String, String> create(@RequestBody CreateRequest request) {
        checkIsUsed();
        if (!repository.existsById(request.reference())) {
            repository.save(new SandboxPayment(request.reference(), request.amount(), request.currency()));
        }
        return Map.of("paymentUrl", OUR_ADDRESS + "/sandbox-pay.html?reference=" + request.reference());
    }

    @GetMapping("/{reference}")
    public SandboxPayment get(@PathVariable String reference) {
        return find(reference);
    }

    @PostMapping("/{reference}/refund")
    public SandboxPayment refund(@PathVariable String reference) {
        SandboxPayment payment = find(reference);
        if (payment.getStatus() != ProviderStatus.SUCCEEDED && payment.getStatus() != ProviderStatus.REFUNDED) {
            throw new BusinessRuleException("NOT_PAID", "Only a paid payment can be refunded.");
        }
        payment.setStatus(ProviderStatus.REFUNDED);
        return repository.save(payment);
    }

    /** The same refundReference always means the same refund, so the money is sent only once. */
    @PostMapping("/{reference}/partial-refunds")
    public SandboxRefund refundPart(@PathVariable String reference, @RequestBody RefundPartRequest request) {
        if (find(reference).getStatus() != ProviderStatus.SUCCEEDED) {
            throw new BusinessRuleException("NOT_PAID", "Only a paid payment can be refunded.");
        }
        return refundRepository.save(new SandboxRefund(request.refundReference(), reference, request.amount()));
    }

    /**
     * The customer clicks a button on the payment page.
     * Use sendWebhook=false to test what happens when our message to the shop gets lost.
     */
    @PostMapping("/{reference}/result")
    public SandboxPayment finish(@PathVariable String reference,
                                 @RequestParam boolean success,
                                 @RequestParam(defaultValue = "true") boolean sendWebhook) {
        checkIsUsed();
        SandboxPayment payment = find(reference);
        if (payment.getStatus() != ProviderStatus.PENDING) {
            throw new BusinessRuleException("ALREADY_FINISHED", "This payment is already finished.");
        }
        payment.setStatus(success ? ProviderStatus.SUCCEEDED : ProviderStatus.FAILED);
        repository.save(payment);
        if (sendWebhook) {
            sendWebhook(payment);
        }
        return payment;
    }

    /** With real payments, nobody may pay with pretend money. Refunds of old test orders still work. */
    private void checkIsUsed() {
        if (razorpaySettings.isOn()) {
            throw new BusinessRuleException("SANDBOX_OFF", "The shop uses Razorpay now. Go back to your order and pay there.");
        }
    }

    private void sendWebhook(SandboxPayment payment) {
        String body = objectMapper.writeValueAsString(
                new WebhookMessage(UUID.randomUUID().toString(), payment.getReference(), payment.getStatus()));
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        try {
            restClient.post().uri("/api/payments/webhooks/sandbox")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Timestamp", timestamp)
                    .header("X-Signature", webhookSignature.sign(timestamp, body))
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            log.warn("The shop did not accept the webhook. Its PaymentJob will ask us later", exception);
        }
    }

    private SandboxPayment find(String reference) {
        return repository.findById(reference)
                .orElseThrow(() -> new NotFoundException("Payment " + reference + " was not found."));
    }
}
