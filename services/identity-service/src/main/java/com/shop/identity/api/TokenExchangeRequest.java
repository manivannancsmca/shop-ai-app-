package com.shop.identity.api;

import jakarta.validation.constraints.NotBlank;

/** customerToken is the token that the service received from its caller. */
public record TokenExchangeRequest(
        @NotBlank String serviceName, @NotBlank String secret, @NotBlank String customerToken) {
}
