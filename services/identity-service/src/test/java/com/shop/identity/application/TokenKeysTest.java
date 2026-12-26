package com.shop.identity.application;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.shop.identity.api.JwksController;
import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.infrastructure.JwtKeyConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenKeysTest {

    private final Instant now = Instant.now();

    @TempDir
    private Path folder;
    private IdentityProperties properties;

    @BeforeEach
    void setUp() {
        properties = new IdentityProperties("http://issuer", Duration.ofMinutes(15), Duration.ofMinutes(2),
                Duration.ofDays(7), Duration.ofSeconds(10), Duration.ofMinutes(30), "", Duration.ofMinutes(30), "",
                folder.resolve("jwt-key.json").toString(), Duration.ofDays(90), "", "", Map.of(), Map.of());
    }

    @Test
    void anOldTokenStillWorksAfterTheChangeButNotForever() throws Exception {
        TokenKeys keys = new TokenKeys(properties);
        TokenService tokens = new TokenService(new JwtKeyConfig().jwtEncoder(keys), properties);
        String oldToken = tokens.createServiceToken("order-service");

        keys.changeKey(now.plus(Duration.ofDays(1)));
        String newToken = tokens.createServiceToken("order-service");

        assertEquals("order-service", decode(keys, oldToken));
        assertEquals("order-service", decode(keys, newToken));

        keys.changeOldKeys(now.plus(Duration.ofDays(1)).plus(Duration.ofMinutes(59)));
        assertEquals(2, keys.all().size());

        keys.changeOldKeys(now.plus(Duration.ofDays(1)).plus(Duration.ofMinutes(61)));
        assertEquals(1, keys.all().size());
        assertThrows(JwtException.class, () -> decode(keys, oldToken));
        assertEquals("order-service", decode(keys, newToken));
    }

    @Test
    void theJobMakesANewKeyAfter90Days() {
        TokenKeys keys = new TokenKeys(properties);
        String first = keys.newest().getKeyID();

        keys.changeOldKeys(now.plus(Duration.ofDays(89)));
        assertEquals(List.of(first), names(keys));

        keys.changeOldKeys(now.plus(Duration.ofDays(91)));
        assertEquals(2, keys.all().size());
        assertEquals(first, names(keys).getLast());
    }

    @Test
    void theSameKeysAreThereAfterARestart() {
        TokenKeys keys = new TokenKeys(properties);
        keys.changeKey(now.plus(Duration.ofHours(1)));

        assertEquals(names(keys), names(new TokenKeys(properties)));
    }

    @Test
    void theFileFromBeforePhase41StillWorks() throws Exception {
        RSAKey oldKey = new RSAKeyGenerator(2048).keyID("old").generate();
        Files.writeString(Path.of(properties.keyFile()), oldKey.toJSONString());

        TokenKeys keys = new TokenKeys(properties);
        assertEquals("old", keys.newest().getKeyID());

        keys.changeKey(now.plus(Duration.ofHours(1)));
        assertEquals("old", new TokenKeys(properties).all().getLast().getKeyID());
    }

    @Test
    void twoChangesInOneMinuteAreRefused() {
        TokenKeys keys = new TokenKeys(properties);

        assertThrows(BusinessRuleException.class, () -> keys.changeKey(now.plusSeconds(10)));
        assertEquals(1, keys.all().size());
    }

    @Test
    void thePublicListHasNoPrivateKey() throws Exception {
        JWKSet list = JWKSet.parse(new JwksController(new TokenKeys(properties)).publicKeys());

        assertEquals(1, list.size());
        assertFalse(list.getKeys().getFirst().isPrivate());
    }

    /** We compare only names. If a test fails, no private key is written into the log. */
    private List<String> names(TokenKeys keys) {
        return keys.all().stream().map(RSAKey::getKeyID).toList();
    }

    /** Like our other services: finds the key of the token in the list. */
    private String decode(TokenKeys keys, String token) {
        return NimbusJwtDecoder
                .withJwkSource((selector, context) -> selector.select(
                        new JWKSet(List.copyOf(keys.all()))))
                .build().decode(token).getSubject();
    }
}
