package com.shop.identity.infrastructure;

import com.shop.identity.application.NotificationClient;
import com.shop.identity.application.ServiceUnavailableException;
import com.shop.identity.application.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls notification-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpNotificationClient implements NotificationClient {

    private record LinkEmail(String email, String fullName, String link) {
    }

    private record AccountDeletedEmail(String email, String fullName) {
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
        send("/internal/password-reset-emails", new LinkEmail(email, fullName, link));
    }

    @Override
    public void sendEmailChangeEmail(String newEmail, String fullName, String link) {
        try {
            send("/internal/email-change-emails", new LinkEmail(newEmail, fullName, link));
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("We cannot send an email now. Please try again later.", exception);
        }
    }

    @Override
    public void sendAccountDeletedEmail(String email, String fullName) {
        send("/internal/account-deleted-emails", new AccountDeletedEmail(email, fullName));
    }

    private void send(String address, Object email) {
        restClient.post().uri(address)
                .headers(headers -> headers.setBearerAuth(tokenService.createServiceToken("identity-service")))
                .body(email)
                .retrieve()
                .toBodilessEntity();
    }
}
