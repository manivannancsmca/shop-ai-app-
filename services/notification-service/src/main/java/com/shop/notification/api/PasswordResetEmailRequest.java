package com.shop.notification.api;

import jakarta.validation.constraints.NotBlank;

public record PasswordResetEmailRequest(@NotBlank String email, @NotBlank String fullName, @NotBlank String link) {
}
