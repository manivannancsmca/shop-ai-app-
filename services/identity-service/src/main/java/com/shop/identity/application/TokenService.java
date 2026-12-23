package com.shop.identity.application;

import com.shop.identity.domain.User;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Creates access tokens (JWT). A JWT is a small signed text that says who somebody is.
 * Other services can check the signature with our public key, without asking us each time.
 */
@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final IdentityProperties properties;

    public TokenService(JwtEncoder jwtEncoder, IdentityProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public String createUserToken(User user) {
        return createToken(user.getId(), user.getRole().name());
    }

    /** For calls from one of our services to another one. */
    public String createServiceToken(String serviceName) {
        return createToken(serviceName, "SERVICE");
    }

    private String createToken(String subject, String role) {
        Instant now = Instant.now();
        // Anyone can read a JWT, so do not put an email or other personal data in it
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .audience(List.of("shop"))
                .subject(subject)
                .claim("roles", List.of(role))
                .issuedAt(now)
                .expiresAt(now.plus(properties.accessTokenValidFor()))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }
}
