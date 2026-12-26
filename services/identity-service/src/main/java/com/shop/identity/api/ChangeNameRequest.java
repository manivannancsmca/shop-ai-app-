package com.shop.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeNameRequest(@NotBlank @Size(max = 100) String fullName) {
}
