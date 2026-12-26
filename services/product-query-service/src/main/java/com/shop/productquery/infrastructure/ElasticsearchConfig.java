package com.shop.productquery.infrastructure;

import co.elastic.clients.transport.rest5_client.low_level.Rest5ClientBuilder;
import org.apache.hc.client5.http.config.RequestConfig;
import org.springframework.boot.elasticsearch.autoconfigure.Rest5ClientBuilderCustomizer;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Normally the Elasticsearch client waits for an answer without a limit. If Elasticsearch hangs,
 * the customer would wait too. After 3 seconds we stop, and CatalogueService uses the list from MySQL.
 * It must be less than the 4 seconds that commerce-mcp-server waits for us, or Ask Kadai gets an error.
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
        request.setResponseTimeout(3, TimeUnit.SECONDS);
    }
}
