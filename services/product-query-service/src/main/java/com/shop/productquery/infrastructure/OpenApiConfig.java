package com.shop.productquery.infrastructure;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/** "/" means: Swagger sends its calls to the address where the page was opened, for example the gateway. */
@Configuration
@OpenAPIDefinition(servers = @Server(url = "/"))
public class OpenApiConfig {
}
