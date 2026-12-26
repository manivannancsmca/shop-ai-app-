package com.shop.payment.infrastructure;

import co.elastic.clients.transport.rest5_client.low_level.Rest5ClientBuilder;
import org.apache.hc.client5.http.config.RequestConfig;
import org.springframework.boot.elasticsearch.autoconfigure.Rest5ClientBuilderCustomizer;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Normally the Elasticsearch client waits for an answer without a limit. After 5 seconds we stop,
 * and PaymentSearchService searches in MySQL. application.yml has no setting for this.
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
