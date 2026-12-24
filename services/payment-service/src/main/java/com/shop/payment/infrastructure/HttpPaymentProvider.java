package com.shop.payment.infrastructure;

import com.shop.payment.application.PaymentProvider;
import com.shop.payment.application.ProviderStatus;
import com.shop.payment.application.ProviderUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

/** Calls the payment provider over HTTP. The timeouts are in application.yml. */
@Component
public class HttpPaymentProvider implements PaymentProvider {

    private record CreateRequest(String reference, BigDecimal amount, String currency) {
    }

    private record CreateAnswer(String paymentUrl) {
    }

    private record RefundPartRequest(String refundReference, BigDecimal amount) {
    }

    private record StatusAnswer(ProviderStatus status) {
    }

    private final RestClient restClient;

    public HttpPaymentProvider(RestClient.Builder builder, @Value("${payment.provider-url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    @Override
    public String createPayment(String reference, BigDecimal amount, String currency) {
        try {
            return restClient.post().uri("/payments")
                    .body(new CreateRequest(reference, amount, currency))
                    .retrieve()
                    .body(CreateAnswer.class)
                    .paymentUrl();
        } catch (RestClientException exception) {
            throw new ProviderUnavailableException(exception);
        }
    }

    @Override
    public ProviderStatus getStatus(String reference) {
        try {
            return restClient.get().uri("/payments/{reference}", reference)
                    .retrieve()
                    .body(StatusAnswer.class)
                    .status();
        } catch (RestClientException exception) {
            throw new ProviderUnavailableException(exception);
        }
    }

    @Override
    public void refund(String reference) {
        try {
            restClient.post().uri("/payments/{reference}/refund", reference)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new ProviderUnavailableException(exception);
        }
    }

    @Override
    public void refundPart(String reference, String refundReference, BigDecimal amount) {
        try {
            restClient.post().uri("/payments/{reference}/partial-refunds", reference)
                    .body(new RefundPartRequest(refundReference, amount))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new ProviderUnavailableException(exception);
        }
    }
}
