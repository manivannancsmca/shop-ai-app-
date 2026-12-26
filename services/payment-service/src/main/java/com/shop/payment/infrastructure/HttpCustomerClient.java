package com.shop.payment.infrastructure;

import com.shop.payment.application.Customer;
import com.shop.payment.application.CustomerClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Calls identity-service over HTTP. The timeouts are in application.yml. */
@Component
public class HttpCustomerClient implements CustomerClient {

    private final RestClient restClient;
    private final ServiceTokenClient serviceTokenClient;

    public HttpCustomerClient(RestClient.Builder builder, ServiceTokenClient serviceTokenClient,
                              @Value("${services.identity.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
        this.serviceTokenClient = serviceTokenClient;
    }

    @Override
    public List<Customer> getCustomers(List<String> customerIds) {
        return restClient.post().uri("/internal/users/list")
                .headers(headers -> headers.setBearerAuth(serviceTokenClient.getToken()))
                .body(customerIds)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }
}
