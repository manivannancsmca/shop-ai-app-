package com.shop.productquery.infrastructure;

import com.shop.productquery.application.ServiceUnavailableException;
import com.shop.productquery.application.StockClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/** Calls inventory-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpStockClient implements StockClient {

    private final RestClient restClient;

    public HttpStockClient(RestClient.Builder builder, @Value("${services.inventory.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    @Override
    public List<Long> findProductsInStock() {
        try {
            return restClient.get()
                    .uri("/api/stock/available-products")
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Long>>() { });
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException(
                    "We cannot check the stock now. Please remove the filter \"In stock\".", exception);
        }
    }
}
