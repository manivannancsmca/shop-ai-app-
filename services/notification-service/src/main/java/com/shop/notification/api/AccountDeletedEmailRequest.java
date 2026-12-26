package com.shop.notification.api;

import jakarta.validation.constraints.NotBlank;

public record AccountDeletedEmailRequest(@NotBlank String email, @NotBlank String fullName) {
}
