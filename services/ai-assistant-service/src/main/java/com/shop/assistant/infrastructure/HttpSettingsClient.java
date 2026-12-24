package com.shop.assistant.infrastructure;

import com.shop.assistant.application.AssistantSettings;
import com.shop.assistant.application.SettingsClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Component
public class HttpSettingsClient implements SettingsClient {

    private final RestClient restClient;
    private final ServiceTokenClient serviceTokenClient;

    public HttpSettingsClient(@Value("${services.governance.url}") String url, ServiceTokenClient serviceTokenClient) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(requestFactory).build();
        this.serviceTokenClient = serviceTokenClient;
    }

    @Override
    public AssistantSettings getSettings() {
        return restClient.get().uri("/internal/ai/settings")
                .headers(headers -> headers.setBearerAuth(serviceTokenClient.getToken()))
                .retrieve()
                .body(AssistantSettings.class);
    }
}
