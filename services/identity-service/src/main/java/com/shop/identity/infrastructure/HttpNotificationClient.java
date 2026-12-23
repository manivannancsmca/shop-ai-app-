package com.shop.identity.infrastructure;

import com.shop.identity.application.NotificationClient;
import com.shop.identity.application.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls notification-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpNotificationClient implements NotificationClient {

    private record PasswordResetEmail(String email, String fullName, String link) {
    }

    private final RestClient restClient;
    private final TokenService tokenService;

    public HttpNotificationClient(RestClient.Builder builder, TokenService tokenService,
                                  @Value("${services.notification.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
        this.tokenService = tokenService;
    }

    @Override
    public void sendPasswordResetEmail(String email, String fullName, String link) {
        restClient.post().uri("/internal/password-reset-emails")
                .headers(headers -> headers.setBearerAuth(tokenService.createServiceToken("identity-service")))
                .body(new PasswordResetEmail(email, fullName, link))
                .retrieve()
                .toBodilessEntity();
    }
}
