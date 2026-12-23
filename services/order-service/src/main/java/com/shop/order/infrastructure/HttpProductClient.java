package com.shop.order.infrastructure;

import com.shop.order.application.ProductClient;
import com.shop.order.application.ProductInfo;
import com.shop.order.application.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/** Calls product-command-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpProductClient implements ProductClient {

    private final RestClient restClient;

    public HttpProductClient(RestClient.Builder builder, @Value("${services.product.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    @Override
    public List<ProductInfo> getProducts(List<Long> productIds) {
        try {
            return restClient.get()
                    .uri(uri -> uri.path("/internal/products").queryParam("ids", productIds).build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ProductInfo>>() { });
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("We cannot check the price now. Please try again.", exception);
        }
    }
}
