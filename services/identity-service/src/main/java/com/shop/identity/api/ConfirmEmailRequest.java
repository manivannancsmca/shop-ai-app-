package com.shop.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The token is the last part of the link in the email, after "token=". */
public record ConfirmEmailRequest(@NotBlank @Size(max = 200) String token) {
}
