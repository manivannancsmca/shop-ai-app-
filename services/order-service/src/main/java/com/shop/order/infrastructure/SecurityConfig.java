package com.shop.order.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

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
                .requestMatchers(HttpMethod.POST, "/api/visits").permitAll() // guests visit the shop too
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/internal/**").hasRole("SERVICE") // only our own services
                // An AI application may read orders and prepare a quote for the customer...
                .requestMatchers(HttpMethod.GET, "/api/orders/**").hasRole("CUSTOMER")
                .requestMatchers(HttpMethod.POST, "/api/quotes").hasRole("CUSTOMER")
                // ...but only the customer can place or cancel an order, see the address of a quote, or try coupons
                .requestMatchers("/api/quotes/**", "/api/orders/**", "/api/coupons/**", "/api/delivery-slots")
                .access(AuthorizationManagers.allOf(AuthorityAuthorizationManager.hasRole("CUSTOMER"), fromBrowser()))
                .anyRequest().denyAll());
        http.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()));
        return http.build();
    }

    /** The token of the browser has the audience "shop". commerce-mcp-server gets one with "order-service". */
    private AuthorizationManager<RequestAuthorizationContext> fromBrowser() {
        return (login, context) -> new AuthorizationDecision(
                login.get() instanceof JwtAuthenticationToken token && token.getToken().getAudience().contains("shop"));
    }
}
