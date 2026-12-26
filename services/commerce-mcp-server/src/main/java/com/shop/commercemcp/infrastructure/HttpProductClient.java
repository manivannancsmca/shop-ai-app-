package com.shop.commercemcp.infrastructure;

import com.shop.commercemcp.application.ProductClient;
import com.shop.commercemcp.application.ReviewClient;
import com.shop.commercemcp.application.ShopUnavailableException;
import com.shop.commercemcp.domain.Product;
import com.shop.commercemcp.domain.Rating;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Asks three services: product-query-service for the products, inventory-service for the stock,
 * and product-command-service for the ratings and for products that go well together.
 * It uses only the public addresses, so an AI can never see more than a customer.
 */
@Component
public class HttpProductClient implements ProductClient {

    private static final Logger log = LoggerFactory.getLogger(HttpProductClient.class);
    private static final int MAX_PRODUCTS = 4; // more products mean more tokens, and a slower answer
    private static final int MAX_DESCRIPTION = 500; // letters

    private final RestClient restClient;
    private final ReviewClient reviewClient;
    private final String productUrl;
    private final String productCommandUrl;
    private final String inventoryUrl;

    public HttpProductClient(RestClient.Builder builder,
                             ReviewClient reviewClient,
                             @Value("${services.product-query.url}") String productUrl,
                             @Value("${services.product-command.url}") String productCommandUrl,
                             @Value("${services.inventory.url}") String inventoryUrl) {
        this.restClient = builder.build();
        this.reviewClient = reviewClient;
        this.productUrl = productUrl;
        this.productCommandUrl = productCommandUrl;
        this.inventoryUrl = inventoryUrl;
    }

    @Override
    public List<Product> findProducts(String text, String category, BigDecimal maxPrice) {
        try {
            return addStockAndRating(search(text, category, maxPrice));
        } catch (RestClientException exception) {
            log.error("We cannot search the products", exception);
            throw new ShopUnavailableException("The product search is not available now.");
        }
    }

    @Override
    public List<Product> findMatches(Long productId) {
        try {
            List<FoundProduct> matches = restClient.get()
                    .uri(productCommandUrl + "/api/product-matches?productId={id}", productId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            return addStockAndRating(matches);
        } catch (RestClientException exception) {
            log.error("We cannot read the matching products", exception);
            throw new ShopUnavailableException("The matching products are not available now.");
        }
    }

    private List<Product> addStockAndRating(List<FoundProduct> found) {
        if (found.isEmpty()) {
            return List.of();
        }
        List<Long> ids = found.stream().map(FoundProduct::id).toList();
        Map<Long, Integer> stock = getStock(ids);
        Map<Long, Rating> ratings = reviewClient.getRatings(ids);
        return found.stream()
                .map(product -> product.toProduct(stock.getOrDefault(product.id(), 0), ratings.get(product.id())))
                .toList();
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

        /** rating is null if there are no reviews. */
        Product toProduct(int available, Rating rating) {
            String shortDescription = description.length() <= MAX_DESCRIPTION
                    ? description : description.substring(0, MAX_DESCRIPTION) + "...";
            return new Product(id, name, shortDescription, brand, category, price, currency, attributes, available,
                    rating == null ? null : rating.averageRating(), rating == null ? 0 : rating.reviewCount());
        }
    }
}
