package com.shop.identity.api;

import com.nimbusds.jose.jwk.JWKSet;
import com.shop.identity.application.TokenKeys;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Map;

/**
 * Our public keys. The other services read them here, to check the signature of a token.
 * If a token has a key that they do not know, they read this list again.
 */
@RestController
public class JwksController {

    private final TokenKeys tokenKeys;

    public JwksController(TokenKeys tokenKeys) {
        this.tokenKeys = tokenKeys;
    }

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> publicKeys() {
        return new JWKSet(new ArrayList<>(tokenKeys.all())).toPublicJWKSet().toJSONObject();
    }
}
