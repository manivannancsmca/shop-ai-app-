package com.shop.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The token is the last part of the link in the email, after "token=". */
public record ResetPasswordRequest(
        @NotBlank @Size(max = 200) String token,
        @NotNull @Size(min = 10, max = 72, message = "Use 10 to 72 characters.") String newPassword) {
}
