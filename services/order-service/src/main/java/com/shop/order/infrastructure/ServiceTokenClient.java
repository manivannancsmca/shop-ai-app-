package com.shop.order.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;

/**
 * Gets a token that says "I am order-service". The other services need it for their /internal
 * addresses. We do not send the customer's token there, because a customer may not call them.
 */
@Component
public class ServiceTokenClient {

    private record TokenRequest(String serviceName, String secret) {
    }

    private record TokenAnswer(String accessToken, long expiresInSeconds) {
    }

    private final RestClient restClient;
    private final String secret;
    private String token;
    private Instant renewAt = Instant.EPOCH;

    public ServiceTokenClient(RestClient.Builder builder,
                              @Value("${services.identity.url}") String url,
                              @Value("${services.identity.secret}") String secret) {
        this.restClient = builder.baseUrl(url).build();
        this.secret = secret;
    }

    /** Uses the same token again until 1 minute before it expires. */
    public synchronized String getToken() {
        if (Instant.now().isAfter(renewAt)) {
            TokenAnswer answer = restClient.post().uri("/internal/service-token")
                    .body(new TokenRequest("order-service", secret))
                    .retrieve()
                    .body(TokenAnswer.class);
            token = answer.accessToken();
            renewAt = Instant.now().plusSeconds(answer.expiresInSeconds() - 60);
        }
        return token;
    }
}
