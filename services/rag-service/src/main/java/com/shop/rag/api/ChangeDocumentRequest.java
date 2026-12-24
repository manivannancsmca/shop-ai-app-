package com.shop.rag.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** version = the version that the admin saw. If it is old, the change is refused. */
public record ChangeDocumentRequest(
        @NotNull Integer version,
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 50_000) String text) {
}
