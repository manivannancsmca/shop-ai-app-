package com.shop.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 200) String email,
        @NotBlank @Size(max = 200) String password) {
}
