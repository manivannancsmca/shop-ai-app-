package com.shop.gateway;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.StatusAssertions;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.net.URI;

/** The real gateway with its real routes, but nothing answers on the port of Redis. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.data.redis.port=1")
class LoginNeedsRedisFilterTest {

    @LocalServerPort
    private int port;

    /** The last one is "login" too: %6C is the letter l. */
    @ParameterizedTest
    @ValueSource(strings = {"login", "register", "forgot-password", "reset-password",
            "change-password", "change-email", "delete-account", "%6Cogin"})
    void withoutRedisNobodyCanTryPasswords(String address) {
        call("/api/auth/" + address).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void withoutRedisCustomersCanStillShop() {
        call("/api/cart").isEqualTo(HttpStatus.OK);
        call("/api/auth/refresh").isEqualTo(HttpStatus.OK); // else everybody would lose the login
    }

    private StatusAssertions call(String path) {
        return WebTestClient.bindToServer().build().post()
                .uri(URI.create("http://localhost:" + port + path)).exchange().expectStatus();
    }

    @TestConfiguration
    static class NoServices {

        /** Answers instead of the service, after our own filters and the limit. */
        @Bean
        @Order(1000)
        GlobalFilter answer() {
            return (exchange, chain) -> {
                exchange.getResponse().setStatusCode(HttpStatus.OK);
                return exchange.getResponse().setComplete();
            };
        }
    }
}
