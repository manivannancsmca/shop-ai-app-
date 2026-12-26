package com.shop.notification.api;

import jakarta.validation.constraints.NotBlank;

public record LinkEmailRequest(@NotBlank String email, @NotBlank String fullName, @NotBlank String link) {
}
