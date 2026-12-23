package com.shop.order.infrastructure;

import com.shop.order.application.ServiceUnavailableException;
import com.shop.order.application.StockClient;
import com.shop.order.application.StockInfo;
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
    public List<StockInfo> getStock(List<Long> productIds) {
        try {
            return restClient.get()
                    .uri(uri -> uri.path("/internal/stock").queryParam("productIds", productIds).build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<StockInfo>>() { });
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("We cannot check the stock now. Please try again.", exception);
        }
    }
}
