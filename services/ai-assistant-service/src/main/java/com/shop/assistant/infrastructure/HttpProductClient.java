package com.shop.assistant.infrastructure;

import com.shop.assistant.application.ProductClient;
import com.shop.assistant.application.ServiceUnavailableException;
import com.shop.assistant.domain.Product;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Asks two services: product-query-service for the products, and inventory-service for the stock.
 * It uses only the public addresses, so the assistant can never see more than a customer.
 */
@Component
public class HttpProductClient implements ProductClient {

    private static final int MAX_PRODUCTS = 4; // more products mean more tokens, and a slower answer

    private final RestClient restClient;
    private final String productUrl;
    private final String inventoryUrl;

    public HttpProductClient(@Value("${services.product-query.url}") String productUrl,
                             @Value("${services.inventory.url}") String inventoryUrl) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
        this.productUrl = productUrl;
        this.inventoryUrl = inventoryUrl;
    }

    @Override
    public List<Product> findProducts(String text, String category, BigDecimal maxPrice) {
        try {
            List<FoundProduct> found = search(text, category, maxPrice);
            if (found.isEmpty()) {
                return List.of();
            }
            Map<Long, Integer> stock = getStock(found.stream().map(FoundProduct::id).toList());
            return found.stream()
                    .map(product -> product.withStock(stock.getOrDefault(product.id(), 0)))
                    .toList();
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("We cannot search the products now. Please try again.", exception);
        }
    }

    private List<FoundProduct> search(String text, String category, BigDecimal maxPrice) {
        // {q} and so on: Spring replaces and encodes the values, so special letters are safe
        SearchResult result = restClient.get()
                .uri(productUrl, uri -> uri.path("/api/search/products")
                        .queryParamIfPresent("q", Optional.ofNullable(text))
                        .queryParamIfPresent("category", Optional.ofNullable(category))
                        .queryParamIfPresent("maxPrice", Optional.ofNullable(maxPrice))
                        .queryParam("size", MAX_PRODUCTS)
                        .build())
                .retrieve()
                .body(SearchResult.class);
        return result.products();
    }

    private Map<Long, Integer> getStock(List<Long> productIds) {
        List<Stock> stock = restClient.get()
                .uri(inventoryUrl, uri -> uri.path("/api/stock").queryParam("productIds", productIds).build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        return stock.stream().collect(Collectors.toMap(Stock::productId, Stock::available));
    }

    private record SearchResult(List<FoundProduct> products) {
    }

    private record Stock(Long productId, int available) {
    }

    private record FoundProduct(Long id, String name, String description, String brand, String category,
                                BigDecimal price, String currency, Map<String, String> attributes) {

        Product withStock(int available) {
            return new Product(id, name, description, brand, category, price, currency, attributes, available);
        }
    }
}
