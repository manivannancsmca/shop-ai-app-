package com.shop.productcommand.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SaveReviewRequest(
        @NotNull Long productId,
        @NotNull(message = "Choose 1 to 5 stars.")
        @Min(value = 1, message = "Choose 1 to 5 stars.")
        @Max(value = 5, message = "Choose 1 to 5 stars.") Integer rating,
        @NotBlank(message = "Write a few words.")
        @Size(max = 2000, message = "Write at most 2000 characters.") String text) {
}
