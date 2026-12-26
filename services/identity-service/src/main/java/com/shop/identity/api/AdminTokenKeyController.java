package com.shop.identity.api;

import com.nimbusds.jose.jwk.RSAKey;
import com.shop.identity.application.TokenKeys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** Shows and changes the keys for our tokens. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/token-keys")
public class AdminTokenKeyController {

    private static final Logger log = LoggerFactory.getLogger(AdminTokenKeyController.class);

    private final TokenKeys tokenKeys;

    public AdminTokenKeyController(TokenKeys tokenKeys) {
        this.tokenKeys = tokenKeys;
    }

    @GetMapping
    public List<TokenKeyResponse> list() {
        RSAKey newest = tokenKeys.newest();
        return tokenKeys.all().stream()
                .map(key -> new TokenKeyResponse(key.getKeyID(), TokenKeys.createdAt(key), key.equals(newest)))
                .toList();
    }

    /** Creates a new key that signs from now on. The old one still works for one hour. */
    @PostMapping
    public List<TokenKeyResponse> change(@AuthenticationPrincipal Jwt login) {
        tokenKeys.changeKey(Instant.now());
        log.info("Admin {} changed the token key", login.getSubject());
        return list();
    }
}
