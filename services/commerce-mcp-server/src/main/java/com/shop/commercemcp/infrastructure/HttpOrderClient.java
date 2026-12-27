package com.shop.commercemcp.infrastructure;

import com.shop.commercemcp.application.OrderClient;
import com.shop.commercemcp.application.ShopUnavailableException;
import com.shop.commercemcp.domain.Order;
import com.shop.commercemcp.domain.OrderReturn;
import com.shop.commercemcp.domain.PreparedOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Component
public class HttpOrderClient implements OrderClient {

    private static final Logger log = LoggerFactory.getLogger(HttpOrderClient.class);

    /** A model does not know our status names, so we explain them. */
    private static final Map<String, String> MEANINGS = Map.of(
            "PLACED", "We received the order and check the stock.",
            "STOCK_RESERVED", "The products are reserved. We wait for the payment.",
            "CONFIRMED", "The order is paid. We pack it now. It is not shipped yet.",
            "PACKED", "The order is paid and packed. It waits for the courier. It is not shipped yet.",
            "SHIPPED", "The parcel is on the way to the customer. It is not delivered yet.",
            "DELIVERED", "The parcel arrived.",
            "CANCELLED", "The order is cancelled. Nothing will be sent.",
            "REFUND_PENDING", "The order is cancelled. The money is on the way back to the customer.",
            "REFUNDED", "The order is cancelled and the money was paid back.");

    private final RestClient restClient;
    private final TokenExchangeClient tokenExchangeClient;

    public HttpOrderClient(RestClient.Builder builder, @Value("${services.order.url}") String url,
                           TokenExchangeClient tokenExchangeClient) {
        this.restClient = builder.baseUrl(url).build();
        this.tokenExchangeClient = tokenExchangeClient;
    }

    @Override
    public List<Order> findLastOrders(String customerToken) {
        return get(customerToken, "/api/orders?page=0&size=5", FoundOrders.class).orders().stream()
                .map(FoundOrder::toOrder).toList();
    }

    @Override
    public List<Order> findOrder(String customerToken, long orderId) {
        try {
            return List.of(get(customerToken, "/api/orders/" + orderId, FoundOrder.class).toOrder());
        } catch (HttpClientErrorException.NotFound exception) {
            return List.of();
        }
    }

    @Override
    public List<OrderReturn> findLastReturns(String customerToken) {
        return Arrays.stream(get(customerToken, "/api/orders/returns", FoundReturn[].class))
                .map(FoundReturn::toOrderReturn).toList();
    }

    @Override
    public PreparedOrder prepareOrder(String customerToken, long productId, int quantity) {
        QuoteRequest request = new QuoteRequest(List.of(new QuoteItem(productId, quantity)));
        try {
            String orderToken = tokenExchangeClient.exchange(customerToken);
            return restClient.post().uri("/api/quotes")
                    .headers(headers -> headers.setBearerAuth(orderToken))
                    .body(request)
                    .retrieve()
                    .body(PreparedOrder.class); // the answer has the address too, but we do not take it
        } catch (HttpClientErrorException.Conflict exception) {
            // For example "Not enough stock". order-service wrote this text for customers
            return PreparedOrder.withProblem(exception.getResponseBodyAs(Problem.class).detail());
        } catch (RestClientException exception) {
            log.error("We cannot prepare the order", exception);
            throw new ShopUnavailableException("We cannot prepare an order now.");
        }
    }

    private <T> T get(String customerToken, String address, Class<T> type) {
        try {
            String orderToken = tokenExchangeClient.exchange(customerToken);
            return restClient.get().uri(address)
                    .headers(headers -> headers.setBearerAuth(orderToken))
                    .retrieve()
                    .body(type);
        } catch (HttpClientErrorException.NotFound exception) {
            throw exception;
        } catch (RestClientException exception) {
            log.error("We cannot read the orders", exception);
            throw new ShopUnavailableException("The orders are not available now.");
        }
    }

    private record QuoteRequest(List<QuoteItem> items) {
    }

    private record QuoteItem(long productId, int quantity) {
    }

    private record Problem(String detail) {
    }

    private record FoundOrders(List<FoundOrder> orders) {
    }

    /** Only the fields we need. The answer of order-service has more, for example the address. */
    private record FoundOrder(Long id, String orderNumber, String status, List<Order.Item> items, BigDecimal total,
                              String currency, Instant placedAt, String courier, String trackingNumber,
                              String deliveryTime, List<Step> progress) {

        Order toOrder() {
            return new Order(id, orderNumber, status, MEANINGS.get(status), progress.getLast().changedAt(), placedAt,
                    items, total, currency, courier, trackingNumber, deliveryTime);
        }
    }

    private record Step(Instant changedAt) {
    }

    /** Here too, we take only the fields we need. The reason of the customer stays in order-service. */
    private record FoundReturn(String returnNumber, Long orderId, String productName, int quantity, String status,
                               BigDecimal refundAmount, String currency, String answer, String courier,
                               String trackingNumber) {

        OrderReturn toOrderReturn() {
            // An order number is always "KD-" and the id, see Order in order-service
            return new OrderReturn(returnNumber, "KD-" + orderId, productName, quantity, status, refundAmount, currency,
                    answer, courier, trackingNumber);
        }
    }
}
