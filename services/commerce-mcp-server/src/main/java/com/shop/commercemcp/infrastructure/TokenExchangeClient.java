package com.shop.commercemcp.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * We never send the token that we received to another service. identity-service gives us a new one
 * for the same customer, and that one works only at order-service.
 */
@Component
public class TokenExchangeClient {

    private record ExchangeRequest(String serviceName, String secret, String customerToken) {
    }

    private record ExchangeAnswer(String accessToken) {
    }

    private final RestClient restClient;
    private final String secret;

    public TokenExchangeClient(RestClient.Builder builder,
                               @Value("${services.identity.url}") String url,
                               @Value("${services.identity.secret}") String secret) {
        this.restClient = builder.baseUrl(url).build();
        this.secret = secret;
    }

    public String exchange(String customerToken) {
        return restClient.post().uri("/internal/token-exchange")
                .body(new ExchangeRequest("commerce-mcp-server", secret, customerToken))
                .retrieve()
                .body(ExchangeAnswer.class)
                .accessToken();
    }
}
