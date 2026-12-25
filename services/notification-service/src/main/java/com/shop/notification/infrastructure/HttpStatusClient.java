package com.shop.notification.infrastructure;

import com.shop.notification.application.StatusClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls order-service and ai-governance-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpStatusClient implements StatusClient {

    private record StuckOrders(long count) {
    }

    private record AiMoney(int usedPercent) {
    }

    private final RestClient restClient;
    private final ServiceTokenClient serviceTokenClient;
    private final String orderUrl;
    private final String governanceUrl;

    public HttpStatusClient(RestClient.Builder builder, ServiceTokenClient serviceTokenClient,
                            @Value("${services.order.url}") String orderUrl,
                            @Value("${services.governance.url}") String governanceUrl) {
        this.restClient = builder.build();
        this.serviceTokenClient = serviceTokenClient;
        this.orderUrl = orderUrl;
        this.governanceUrl = governanceUrl;
    }

    @Override
    public long countStuckOrders() {
        return get(orderUrl + "/internal/orders/stuck", StuckOrders.class).count();
    }

    @Override
    public int getUsedAiPercent() {
        return get(governanceUrl + "/internal/ai/money", AiMoney.class).usedPercent();
    }

    private <T> T get(String url, Class<T> answerType) {
        return restClient.get().uri(url)
                .headers(headers -> headers.setBearerAuth(serviceTokenClient.getToken()))
                .retrieve()
                .body(answerType);
    }
}
