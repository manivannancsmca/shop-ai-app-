package com.shop.assistant.infrastructure;

import com.shop.assistant.application.KnowledgeClient;
import com.shop.assistant.domain.Evidence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;

@Component
public class HttpKnowledgeClient implements KnowledgeClient {

    private static final Logger log = LoggerFactory.getLogger(HttpKnowledgeClient.class);

    private final RestClient restClient;

    public HttpKnowledgeClient(@Value("${services.rag.url}") String url) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(10)); // the first search must load the model
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(requestFactory).build();
    }

    @Override
    public List<Evidence> search(String question) {
        try {
            return restClient.get()
                    .uri("/api/knowledge/search?q={q}", question)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
        } catch (RestClientException exception) {
            // Questions about products still work without the documents
            log.warn("We cannot search the documents: {}", exception.getMessage());
            return List.of();
        }
    }
}
