package com.shop.identity.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    /** Most addresses must be open: people use them before they are logged in. */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // CSRF: our only cookie is SameSite=Strict, so another website cannot make the browser send it
        http.csrf(csrf -> csrf.disable());
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.authorizeHttpRequests(requests -> requests
                .requestMatchers("/api/auth/account", "/api/auth/change-password", "/api/auth/change-email",
                        "/api/auth/confirm-email", "/api/auth/delete-account").hasRole("CUSTOMER")
                .requestMatchers("/api/auth/**", "/.well-known/jwks.json").permitAll()
                // The services send their secret here
                .requestMatchers("/internal/service-token", "/internal/token-exchange").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/internal/users/**", "/internal/admins").hasRole("SERVICE") // only our own services
                .requestMatchers("/actuator/health/**", "/error").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .anyRequest().denyAll());
        http.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()));
        return http.build();
    }

    /** bcrypt is slow on purpose, so guessing passwords takes very long. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
