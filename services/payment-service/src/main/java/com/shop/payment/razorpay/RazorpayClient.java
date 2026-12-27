package com.shop.payment.razorpay;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.shop.payment.application.ProviderUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.function.Supplier;

/**
 * The calls to Razorpay, see https://razorpay.com/docs/api. The timeouts are in application.yml.
 * All amounts are in paise: 100 means 1 rupee.
 */
@Component
public class RazorpayClient {

    private static final Logger log = LoggerFactory.getLogger(RazorpayClient.class);

    record Order(String id) {
    }

    /** status: created, authorized, captured, refunded or failed. */
    record Payment(String id, long amount, String currency, String status) {
    }

    /** status: pending, processed or failed. */
    record Refund(String id, long amount, String receipt, String status) {
    }

    private record NewOrder(long amount, String currency, String receipt) {
    }

    private record Capture(long amount, String currency) {
    }

    private record NewRefund(long amount, String receipt) {
    }

    private record Payments(@JsonProperty("items") List<Payment> items) {
    }

    private record Refunds(@JsonProperty("items") List<Refund> items) {
    }

    private final RestClient restClient;

    public RazorpayClient(RestClient.Builder builder, RazorpaySettings settings) {
        this.restClient = builder.baseUrl(settings.getUrl())
                .defaultHeaders(headers -> headers.setBasicAuth(settings.getKeyId(), settings.getKeySecret()))
                .build();
    }

    /** Two calls with the same receipt make two orders. See RazorpayPaymentProvider.createPayment. */
    Order createOrder(long amount, String currency, String receipt) {
        return call(() -> restClient.post().uri("/orders")
                .body(new NewOrder(amount, currency, receipt))
                .retrieve()
                .body(Order.class));
    }

    /** One order can have several payments: each failed try is one too. */
    List<Payment> getPayments(String orderId) {
        return call(() -> restClient.get().uri("/orders/{id}/payments", orderId)
                .retrieve()
                .body(Payments.class))
                .items();
    }

    /** Takes the money that the bank of the customer has reserved for us. */
    void capture(Payment payment) {
        call(() -> restClient.post().uri("/payments/{id}/capture", payment.id())
                .body(new Capture(payment.amount(), payment.currency()))
                .retrieve()
                .toBodilessEntity());
    }

    List<Refund> getRefunds(String paymentId) {
        return call(() -> restClient.get().uri("/payments/{id}/refunds?count=100", paymentId)
                .retrieve()
                .body(Refunds.class))
                .items();
    }

    /** With the same receipt in the header, Razorpay sends the money only once, also if we call it twice. */
    Refund createRefund(String paymentId, long amount, String receipt) {
        return call(() -> restClient.post().uri("/payments/{id}/refund", paymentId)
                .header("X-Refund-Idempotency", receipt)
                .body(new NewRefund(amount, receipt))
                .retrieve()
                .body(Refund.class));
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.Unauthorized exception) {
            log.error("Razorpay does not accept our keys. "
                    + "Check RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in infra\\.env, then start payment-service again");
            throw new ProviderUnavailableException(exception);
        } catch (HttpClientErrorException.BadRequest exception) {
            log.warn("Razorpay refused the call: {}. If it was a refund, the balance of our Razorpay account can be too small",
                    exception.getResponseBodyAsString());
            throw new ProviderUnavailableException(exception);
        } catch (RestClientException exception) {
            throw new ProviderUnavailableException(exception);
        }
    }
}
