package com.shop.identity.api;

import jakarta.validation.constraints.NotBlank;

public record ServiceTokenRequest(@NotBlank String serviceName, @NotBlank String secret) {
}
