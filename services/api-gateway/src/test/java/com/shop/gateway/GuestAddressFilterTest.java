package com.shop.gateway;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

/** The real gateway with its real routes. Instead of the service, we answer with the address that it would get. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.data.redis.port=1")
class GuestAddressFilterTest {

    @LocalServerPort
    private int port;

    /** A guest writes a wrong address, to get more questions. */
    @ParameterizedTest
    @CsvSource({
            "/api/ai/chats/1/messages, 200, 127.0.0.1",
            "/api/ai/usage/me, 200, 127.0.0.1",
            "/api/cart, 200, ''",               // the other services do not need it
            "/api/admin/assistant/questions, 401, ''"})
    void theAssistantGetsTheRealAddressOfAGuest(String path, int status, String address) {
        var response = WebTestClient.bindToServer().build().post().uri("http://localhost:" + port + path)
                .header("X-Guest-Address", "1.2.3.4").exchange()
                .expectStatus().isEqualTo(status);
        if (!address.isEmpty()) {
            response.expectHeader().valueEquals("Got-Address", address);
        }
    }

    @TestConfiguration
    static class NoServices {

        @Bean
        @Order(1000)
        GlobalFilter answerWithAddress() {
            return (exchange, chain) -> {
                List<String> address = exchange.getRequest().getHeaders().getOrEmpty("X-Guest-Address");
                exchange.getResponse().setStatusCode(HttpStatus.OK);
                exchange.getResponse().getHeaders().addAll("Got-Address", address);
                return exchange.getResponse().setComplete();
            };
        }
    }
}
