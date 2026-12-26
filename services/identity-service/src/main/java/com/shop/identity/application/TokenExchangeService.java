package com.shop.identity.application;

import com.nimbusds.jose.jwk.JWKSet;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;

/**
 * Changes the token of a customer into a new one for the same customer, but for another service.
 *
 * Why not simply send the first token on? With the token of the browser you can do everything that the
 * customer can do. The new token works only at one service and for a short time. If somebody steals it,
 * the damage is small.
 */
@Service
public class TokenExchangeService {

    private final TokenService tokenService;
    private final IdentityProperties properties;
    private final NimbusJwtDecoder jwtDecoder;

    public TokenExchangeService(TokenService tokenService, IdentityProperties properties, TokenKeys tokenKeys) {
        this.tokenService = tokenService;
        this.properties = properties;
        // Not a bean: Spring would use it for our own addresses too, and it does not check the audience
        this.jwtDecoder = NimbusJwtDecoder.withJwkSource((selector, context) ->
                selector.select(new JWKSet(new ArrayList<>(tokenKeys.all())))).build();
        this.jwtDecoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
    }

    /** The service cannot choose the audience. The rules in application.yml decide it. */
    public String exchange(String serviceName, String customerToken) {
        IdentityProperties.ExchangeRule rule = properties.tokenExchange().get(serviceName);
        if (rule == null) {
            throw new LoginFailedException("This service may not exchange tokens.");
        }
        Jwt oldToken = read(customerToken);
        // Spring accepts an expired token for one more minute, because clocks can differ. We do not renew it
        if (oldToken.getExpiresAt().isBefore(Instant.now())) {
            throw new LoginFailedException("The token has expired.");
        }
        if (!oldToken.getAudience().contains(rule.from())) {
            throw new LoginFailedException("This token was not made for " + serviceName + ".");
        }
        return tokenService.createExchangedToken(oldToken, rule.to());
    }

    /** Checks the signature, the issuer and the expiry time. */
    private Jwt read(String token) {
        try {
            return jwtDecoder.decode(token);
        } catch (JwtException exception) {
            throw new LoginFailedException("The token is not valid.");
        }
    }
}
