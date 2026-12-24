package com.shop.assistant.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;

/** Gets a token that says "I am ai-assistant-service". Other services need it for their /internal addresses. */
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

    public ServiceTokenClient(@Value("${services.identity.url}") String url,
                              @Value("${services.identity.secret}") String secret) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(requestFactory).build();
        this.secret = secret;
    }

    /** Uses the same token again until 1 minute before it expires. */
    public synchronized String getToken() {
        if (Instant.now().isAfter(renewAt)) {
            TokenAnswer answer = restClient.post().uri("/internal/service-token")
                    .body(new TokenRequest("ai-assistant-service", secret))
                    .retrieve()
                    .body(TokenAnswer.class);
            token = answer.accessToken();
            renewAt = Instant.now().plusSeconds(answer.expiresInSeconds() - 60);
        }
        return token;
    }
}
