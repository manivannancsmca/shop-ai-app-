package com.shop.productcommand.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Who may call what. Spring checks the token of every call: the signature, the issuer,
 * the audience and the expiry time. The settings are in application.yml.
 * The gateway checks this too, but a service never trusts that somebody else did the check.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable()); // we use no cookies here, so CSRF is not possible
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.authorizeHttpRequests(requests -> requests
                .requestMatchers("/actuator/health/**", "/error").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/reviews/mine").hasRole("CUSTOMER")
                .requestMatchers(HttpMethod.GET, "/api/reviews", "/api/reviews/ratings",
                        "/api/reviews/rated-products", "/api/reviews/all-ratings").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/product-photos", "/api/product-photos/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/product-matches", "/api/categories").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/published-products/**").permitAll()
                .requestMatchers("/internal/**").hasRole("SERVICE") // only our own services
                .anyRequest().denyAll());
        http.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
