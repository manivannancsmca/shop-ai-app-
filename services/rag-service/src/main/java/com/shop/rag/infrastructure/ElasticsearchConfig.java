package com.shop.rag.infrastructure;

import co.elastic.clients.transport.rest5_client.low_level.Rest5ClientBuilder;
import org.apache.hc.client5.http.config.RequestConfig;
import org.springframework.boot.elasticsearch.autoconfigure.Rest5ClientBuilderCustomizer;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Normally the Elasticsearch client waits for an answer without a limit. If Elasticsearch hangs,
 * the customer would wait too. After 5 seconds we stop, and Ask Kadai says that it cannot read our documents now.
 * application.yml has no setting for this. "socket-timeout" does not stop a request that waits for its answer.
 */
@Configuration
public class ElasticsearchConfig implements Rest5ClientBuilderCustomizer {

    @Override
    public void customize(Rest5ClientBuilder builder) {
        // nothing to change here, but the interface needs this method
    }

    @Override
    public void customize(RequestConfig.Builder request) {
        request.setResponseTimeout(5, TimeUnit.SECONDS);
    }
}
