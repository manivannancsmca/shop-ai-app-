package com.shop.productcommand.api;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Map;

public record CreateProductRequest(
        @NotBlank @Size(max = 50) String sku,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 100) String brand,
        @NotNull Long categoryId,
        @NotNull @Positive(message = "Enter a price above zero.") @Digits(integer = 15, fraction = 2) BigDecimal price,
        @NotNull Map<@NotBlank @Size(max = 100) String, @NotBlank @Size(max = 500) String> attributes) {
}
