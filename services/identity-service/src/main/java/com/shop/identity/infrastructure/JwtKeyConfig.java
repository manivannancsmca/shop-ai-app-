package com.shop.identity.infrastructure;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.shop.identity.application.IdentityProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.UUID;

/**
 * The key pair for our tokens. The private key signs a token, and only this service has it.
 * The public key checks the signature, and everybody may have it (see JwksController).
 */
@Configuration
public class JwtKeyConfig {

    private static final Logger log = LoggerFactory.getLogger(JwtKeyConfig.class);

    /** Reads the key from a file, so tokens still work after a restart. Creates it the first time. */
    @Bean
    public RSAKey jwtKey(IdentityProperties properties) throws IOException, JOSEException, ParseException {
        Path file = Path.of(properties.keyFile());
        if (Files.exists(file)) {
            return RSAKey.parse(Files.readString(file));
        }
        RSAKey newKey = new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(file, newKey.toJSONString());
        log.info("Created a new token key in {}", file.toAbsolutePath().normalize());
        return newKey;
    }

    @Bean
    public JwtEncoder jwtEncoder(RSAKey jwtKey) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwtKey)));
    }
}
