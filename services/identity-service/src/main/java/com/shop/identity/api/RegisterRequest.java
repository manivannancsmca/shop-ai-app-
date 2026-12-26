package com.shop.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Please write your email.") @Email(message = "Please check your email address.")
        @Size(max = 200) String email,
        @NotNull @Size(min = 10, max = 72, message = "Use 10 to 72 characters.") String password,
        @NotBlank(message = "Please write your name.") @Size(max = 100) String fullName) {
}
