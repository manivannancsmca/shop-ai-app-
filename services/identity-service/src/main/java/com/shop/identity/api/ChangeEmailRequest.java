package com.shop.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeEmailRequest(
        @NotBlank @Size(max = 200) String password,
        @NotBlank @Email @Size(max = 200) String newEmail) {
}
