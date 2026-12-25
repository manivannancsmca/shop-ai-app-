package com.shop.notification.infrastructure;

import com.shop.notification.application.UserClient;
import com.shop.notification.application.UserInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Calls identity-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpUserClient implements UserClient {

    private final RestClient restClient;
    private final ServiceTokenClient serviceTokenClient;

    public HttpUserClient(RestClient.Builder builder, ServiceTokenClient serviceTokenClient,
                          @Value("${services.identity.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
        this.serviceTokenClient = serviceTokenClient;
    }

    @Override
    public UserInfo getUser(String customerId) {
        return restClient.get().uri("/internal/users/{id}", customerId)
                .headers(headers -> headers.setBearerAuth(serviceTokenClient.getToken()))
                .retrieve()
                .body(UserInfo.class);
    }

    @Override
    public List<String> getAdminIds() {
        return restClient.get().uri("/internal/admins")
                .headers(headers -> headers.setBearerAuth(serviceTokenClient.getToken()))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }
}
