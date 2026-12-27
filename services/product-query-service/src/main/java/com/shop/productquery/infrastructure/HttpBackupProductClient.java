package com.shop.productquery.infrastructure;

import com.shop.productquery.application.BackupProduct;
import com.shop.productquery.application.BackupProductClient;
import com.shop.productquery.application.NotFoundException;
import com.shop.productquery.application.ProductRating;
import com.shop.productquery.application.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;

/** Calls product-command-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpBackupProductClient implements BackupProductClient {

    private final RestClient restClient;

    public HttpBackupProductClient(RestClient.Builder builder, @Value("${services.product.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    @Override
    public List<BackupProduct> find(String text, String category) {
        return restClient.get()
                // {q} and {category} and not the text itself: "Dairy & Eggs" has a "&", which would end the value
                .uri(uri -> uri.path("/api/published-products")
                        .queryParam("q", "{q}")
                        .queryParam("category", "{category}")
                        .build(orEmpty(text), orEmpty(category)))
                .retrieve()
                .body(new ParameterizedTypeReference<List<BackupProduct>>() { });
    }

    @Override
    public BackupProduct get(Long id) {
        try {
            return restClient.get().uri("/api/published-products/{id}", id).retrieve().body(BackupProduct.class);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new NotFoundException("Product " + id + " was not found.");
        }
    }

    @Override
    public List<Long> findRatedProducts(int minRating) {
        try {
            return restClient.get()
                    .uri("/api/reviews/rated-products?minRating={minRating}", minRating)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Long>>() { });
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("We cannot filter by stars now. Please remove this filter.", exception);
        }
    }

    @Override
    public List<ProductRating> getAllRatings() {
        try {
            return restClient.get()
                    .uri("/api/reviews/all-ratings")
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ProductRating>>() { });
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("We cannot sort by stars now. Please choose another order.", exception);
        }
    }

    private String orEmpty(String value) {
        return Optional.ofNullable(value).orElse("");
    }
}
