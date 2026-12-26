package com.shop.identity.infrastructure;

import com.shop.identity.application.OrderClient;
import com.shop.identity.application.ServiceUnavailableException;
import com.shop.identity.application.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls order-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpOrderClient implements OrderClient {

    private record UnfinishedOrders(long count) {
    }

    private final RestClient restClient;
    private final TokenService tokenService;

    public HttpOrderClient(RestClient.Builder builder, TokenService tokenService,
                           @Value("${services.order.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
        this.tokenService = tokenService;
    }

    @Override
    public long countUnfinished(String customerId) {
        try {
            return restClient.get().uri("/internal/customers/{id}/unfinished-orders", customerId)
                    .headers(headers -> headers.setBearerAuth(tokenService.createServiceToken("identity-service")))
                    .retrieve()
                    .body(UnfinishedOrders.class)
                    .count();
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("We cannot check your orders now. Please try again later.", exception);
        }
    }
}
