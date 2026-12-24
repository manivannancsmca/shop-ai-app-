package com.shop.rag.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DocumentRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 50_000) String text) {
}
