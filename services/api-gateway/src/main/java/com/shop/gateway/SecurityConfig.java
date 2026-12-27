package com.shop.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * The first check of the login token. Each service checks it again and has the detailed rules.
 * The gateway uses WebFlux, so the class names are a little different from the other services.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {
        http.csrf(csrf -> csrf.disable()); // the only cookie is SameSite=Strict, see identity-service
        http.cors(Customizer.withDefaults());
        http.authorizeExchange(requests -> requests
                // Open for everybody
                .pathMatchers("/api/auth/**").permitAll()
                .pathMatchers(HttpMethod.GET, "/api/products/**", "/api/search/**", "/api/stock", "/api/knowledge/**").permitAll()
                .pathMatchers(HttpMethod.GET, "/api/reviews", "/api/reviews/ratings").permitAll() // but "/api/reviews/mine" needs a login
                .pathMatchers(HttpMethod.GET, "/api/product-photos/**", "/api/product-matches", "/api/categories").permitAll()
                .pathMatchers(HttpMethod.POST, "/api/visits").permitAll() // only counts, saves no personal data
                .pathMatchers("/api/cart/**").permitAll() // guests have a cart too
                .pathMatchers("/api/ai/**").permitAll() // guests can ask Kadai too, but not about orders
                .pathMatchers("/api/payments/webhooks/**").permitAll() // payment-service checks the signature
                .pathMatchers("/actuator/health/**").permitAll()
                .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**", "/docs/**").permitAll()
                // Only for admins
                .pathMatchers("/api/admin/**").hasRole("ADMIN")
                .pathMatchers("/internal/**").hasRole("SERVICE") // only our own services
                // Everything else needs a login
                .anyExchange().authenticated());
        http.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()));
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${cors.allowed-origins}") List<String> origins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
        cors.setAllowCredentials(true); // needed for the refresh token cookie

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
