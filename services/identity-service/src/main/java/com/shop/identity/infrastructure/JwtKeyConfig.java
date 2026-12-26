package com.shop.identity.infrastructure;

import com.nimbusds.jose.jwk.JWKSet;
import com.shop.identity.application.TokenKeys;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Signs our tokens. It asks TokenKeys for the key each time, because the key can change. */
@Configuration
public class JwtKeyConfig {

    @Bean
    public JwtEncoder jwtEncoder(TokenKeys tokenKeys) {
        return new NimbusJwtEncoder((selector, context) -> selector.select(new JWKSet(tokenKeys.newest())));
    }
}
