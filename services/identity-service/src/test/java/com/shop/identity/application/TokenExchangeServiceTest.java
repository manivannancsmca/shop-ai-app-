package com.shop.identity.application;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.shop.identity.application.IdentityProperties.ExchangeRule;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TokenExchangeServiceTest {

    private final User ann = mock(User.class);
    private RSAKey key;
    private TokenService tokens;
    private TokenExchangeService service;

    @BeforeEach
    void setUp() throws Exception {
        when(ann.getId()).thenReturn("customer-1");
        when(ann.getRole()).thenReturn(Role.CUSTOMER);
        key = new RSAKeyGenerator(2048).generate();
        tokens = createTokenService(Duration.ofMinutes(15));
        TokenKeys tokenKeys = mock(TokenKeys.class);
        when(tokenKeys.all()).thenReturn(List.of(key));
        service = new TokenExchangeService(tokens, properties(Duration.ofMinutes(15)), tokenKeys);
    }

    @Test
    void theNewTokenIsForTheSameCustomerButAnotherService() throws Exception {
        Jwt newToken = decode(service.exchange("ai-assistant-service", tokens.createUserToken(ann)));

        assertEquals(ann.getId(), newToken.getSubject());
        assertEquals(List.of("CUSTOMER"), newToken.getClaimAsStringList("roles"));
        assertEquals(List.of("commerce-mcp"), newToken.getAudience());
        assertEquals(Duration.ofMinutes(2), Duration.between(newToken.getIssuedAt(), newToken.getExpiresAt()));
    }

    @Test
    void theNewTokenNeverLivesLongerThanTheOldOne() throws Exception {
        String oldToken = createTokenService(Duration.ofSeconds(30)).createUserToken(ann);

        Jwt newToken = decode(service.exchange("ai-assistant-service", oldToken));

        assertEquals(decode(oldToken).getExpiresAt(), newToken.getExpiresAt());
    }

    @Test
    void theMcpServerCannotUseTheTokenOfTheBrowser() {
        String browserToken = tokens.createUserToken(ann);

        assertThrows(LoginFailedException.class, () -> service.exchange("commerce-mcp-server", browserToken));
    }

    @Test
    void aServiceWithoutARuleAndAWrongTokenAreRefused() {
        String token = tokens.createUserToken(ann);

        assertThrows(LoginFailedException.class, () -> service.exchange("order-service", token));
        assertThrows(LoginFailedException.class, () -> service.exchange("ai-assistant-service", "not-a-token"));
    }

    @Test
    void anExpiredTokenIsNotRenewed() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("http://issuer").audience(List.of("shop"))
                .subject("customer-1").issuedAt(now.minusSeconds(60)).expiresAt(now.minusSeconds(10)).build();
        String expired = createEncoder().encode(JwtEncoderParameters.from(claims)).getTokenValue();

        assertThrows(LoginFailedException.class, () -> service.exchange("ai-assistant-service", expired));
    }

    private TokenService createTokenService(Duration validFor) {
        return new TokenService(createEncoder(), properties(validFor));
    }

    private JwtEncoder createEncoder() {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    private IdentityProperties properties(Duration accessTokenValidFor) {
        return new IdentityProperties("http://issuer", accessTokenValidFor, Duration.ofMinutes(2), Duration.ofDays(7), Duration.ofSeconds(10),
                Duration.ofMinutes(30), "", Duration.ofMinutes(30), "", "", Duration.ofDays(90), "", "", Map.of(), Map.of(
                "ai-assistant-service", new ExchangeRule("shop", "commerce-mcp"),
                "commerce-mcp-server", new ExchangeRule("commerce-mcp", "order-service")));
    }

    private Jwt decode(String token) throws Exception {
        return NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build().decode(token);
    }
}
