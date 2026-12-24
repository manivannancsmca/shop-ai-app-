package com.shop.commercemcp.infrastructure;

import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.server.McpTransportContextExtractor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.servlet.function.ServerRequest;

import java.util.Map;

/** Our tools do not see the HTTP call. So we take the checked token from it, and give it to them. */
@Configuration
public class McpConfig {

    private static final String LOGIN = "login";

    @Bean
    public McpTransportContextExtractor<ServerRequest> loginExtractor() {
        return request -> {
            // Never empty: SecurityConfig lets nobody in without a valid token
            JwtAuthenticationToken login = (JwtAuthenticationToken) request.principal().orElseThrow();
            return McpTransportContext.create(Map.of(LOGIN, login.getToken()));
        };
    }

    public static Jwt getLogin(McpRequestContext context) {
        return (Jwt) context.transportContext().get(LOGIN);
    }
}
