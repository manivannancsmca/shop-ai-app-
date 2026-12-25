package com.shop.notification.infrastructure;

import com.shop.notification.application.Checkouts;
import com.shop.notification.application.StatusClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls our other applications over HTTP. The timeouts are in application.yml. */
@Component
public class HttpStatusClient implements StatusClient {

    private record StuckOrders(long count) {
    }

    private record AiQuality(String weakAreas) {
    }

    private record AiMoney(int usedPercent) {
    }

    private final RestClient restClient;
    private final ServiceTokenClient serviceTokenClient;
    private final String orderUrl;
    private final String governanceUrl;
    private final String gatewayUrl;

    public HttpStatusClient(RestClient.Builder builder, ServiceTokenClient serviceTokenClient,
                            @Value("${services.order.url}") String orderUrl,
                            @Value("${services.governance.url}") String governanceUrl,
                            @Value("${services.gateway.url}") String gatewayUrl) {
        this.restClient = builder.build();
        this.serviceTokenClient = serviceTokenClient;
        this.orderUrl = orderUrl;
        this.governanceUrl = governanceUrl;
        this.gatewayUrl = gatewayUrl;
    }

    @Override
    public long countStuckOrders() {
        return get(orderUrl + "/internal/orders/stuck", StuckOrders.class).count();
    }

    @Override
    public int getUsedAiPercent() {
        return get(governanceUrl + "/internal/ai/money", AiMoney.class).usedPercent();
    }

    @Override
    public String getWeakAiAreas() {
        return get(governanceUrl + "/internal/ai/quality", AiQuality.class).weakAreas();
    }

    @Override
    public Checkouts countCheckouts() {
        return get(gatewayUrl + "/internal/checkouts", Checkouts.class);
    }

    @Override
    public boolean isRunning(String url) {
        try {
            restClient.get().uri(url + "/actuator/health/readiness").retrieve().toBodilessEntity();
            return true;
        } catch (RestClientException exception) {
            return false; // no answer, or it answers "not ready"
        }
    }

    private <T> T get(String url, Class<T> answerType) {
        return restClient.get().uri(url)
                .headers(headers -> headers.setBearerAuth(serviceTokenClient.getToken()))
                .retrieve()
                .body(answerType);
    }
}
