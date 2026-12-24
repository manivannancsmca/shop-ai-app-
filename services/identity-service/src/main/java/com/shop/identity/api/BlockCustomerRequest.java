package com.shop.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The version is the one that the admin has read. The customer never sees the reason. */
public record BlockCustomerRequest(
        @NotNull Long version,
        @NotBlank @Size(max = 300) String reason) {
}
