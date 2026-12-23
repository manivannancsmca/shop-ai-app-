package com.shop.productcommand.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

/** version = the version the admin saw on the screen. */
public record ChangeDetailsRequest(
        @NotNull Long version,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 100) String brand,
        @NotNull Long categoryId,
        @NotNull Map<@NotBlank @Size(max = 100) String, @NotBlank @Size(max = 500) String> attributes) {
}
