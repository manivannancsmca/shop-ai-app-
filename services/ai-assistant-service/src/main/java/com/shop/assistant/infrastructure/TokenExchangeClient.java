package com.shop.assistant.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * We never send the token of the browser to another service. identity-service gives us a new one
 * for the same customer, and that one works only at commerce-mcp-server and only for 2 minutes.
 */
@Component
public class TokenExchangeClient {

    private record ExchangeRequest(String serviceName, String secret, String customerToken) {
    }

    private record ExchangeAnswer(String accessToken) {
    }

    private final RestClient restClient;
    private final String secret;

    public TokenExchangeClient(@Value("${services.identity.url}") String url,
                               @Value("${services.identity.secret}") String secret) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(requestFactory).build();
        this.secret = secret;
    }

    public String exchange(String customerToken) {
        return restClient.post().uri("/internal/token-exchange")
                .body(new ExchangeRequest("ai-assistant-service", secret, customerToken))
                .retrieve()
                .body(ExchangeAnswer.class)
                .accessToken();
    }
}
