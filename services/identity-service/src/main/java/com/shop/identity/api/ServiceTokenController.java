package com.shop.identity.api;

import com.shop.identity.application.IdentityProperties;
import com.shop.identity.application.LoginFailedException;
import com.shop.identity.application.TokenExchangeService;
import com.shop.identity.application.TokenService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** The login for our own services. The gateway does not forward /internal, so browsers cannot reach it. */
@RestController
public class ServiceTokenController {

    private final TokenService tokenService;
    private final TokenExchangeService tokenExchangeService;
    private final IdentityProperties properties;

    public ServiceTokenController(TokenService tokenService, TokenExchangeService tokenExchangeService,
                                  IdentityProperties properties) {
        this.tokenService = tokenService;
        this.tokenExchangeService = tokenExchangeService;
        this.properties = properties;
    }

    @PostMapping("/internal/service-token")
    public TokenResponse create(@Valid @RequestBody ServiceTokenRequest request) {
        checkSecret(request.serviceName(), request.secret());
        return new TokenResponse(tokenService.createServiceToken(request.serviceName()),
                properties.accessTokenValidFor().toSeconds());
    }

    /** For a service that calls another one for a customer. See TokenExchangeService. */
    @PostMapping("/internal/token-exchange")
    public TokenResponse exchange(@Valid @RequestBody TokenExchangeRequest request) {
        checkSecret(request.serviceName(), request.secret());
        return new TokenResponse(tokenExchangeService.exchange(request.serviceName(), request.customerToken()),
                properties.exchangedTokenValidFor().toSeconds());
    }

    private void checkSecret(String serviceName, String secret) {
        String expected = properties.serviceSecrets().get(serviceName);
        if (expected == null || !isEqual(expected, secret)) {
            throw new LoginFailedException("The service name or secret is wrong.");
        }
    }

    private boolean isEqual(String expected, String received) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8));
    }
}
