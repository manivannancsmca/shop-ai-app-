package com.shop.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 200) String email,
        @NotNull @Size(min = 10, max = 72, message = "Use 10 to 72 characters.") String password,
        @NotBlank @Size(max = 100) String fullName) {
}
