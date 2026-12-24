package com.shop.identity.application;

import com.shop.identity.domain.User;
import org.springframework.security.oauth2.jwt.Jwt;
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
        return createToken(user.getId(), List.of(user.getRole().name()), "shop", validUntil());
    }

    /** For calls from one of our services to another one. */
    public String createServiceToken(String serviceName) {
        return createToken(serviceName, List.of("SERVICE"), "shop", validUntil());
    }

    /** The same person and roles as in the old token, but for another audience. It never lives longer. */
    public String createExchangedToken(Jwt oldToken, String audience) {
        Instant end = Instant.now().plus(properties.exchangedTokenValidFor());
        if (end.isAfter(oldToken.getExpiresAt())) {
            end = oldToken.getExpiresAt();
        }
        return createToken(oldToken.getSubject(), oldToken.getClaimAsStringList("roles"), audience, end);
    }

    private Instant validUntil() {
        return Instant.now().plus(properties.accessTokenValidFor());
    }

    private String createToken(String subject, List<String> roles, String audience, Instant expiresAt) {
        // Anyone can read a JWT, so do not put an email or other personal data in it
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .audience(List.of(audience)) // each service accepts only tokens that are made for it
                .subject(subject)
                .claim("roles", roles)
                .issuedAt(Instant.now())
                .expiresAt(expiresAt)
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }
}
