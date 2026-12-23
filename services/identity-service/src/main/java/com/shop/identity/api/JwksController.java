package com.shop.identity.api;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Our public key. The other services read it here, to check the signature of a token. */
@RestController
public class JwksController {

    private final RSAKey jwtKey;

    public JwksController(RSAKey jwtKey) {
        this.jwtKey = jwtKey;
    }

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> publicKeys() {
        return new JWKSet(jwtKey.toPublicJWK()).toJSONObject();
    }
}
