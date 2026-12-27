package com.shop.productcommand.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** For a new category and for a new name. */
public record SaveCategoryRequest(
        @NotBlank(message = "Enter a name.") @Size(max = 50, message = "Use at most 50 letters.") String name) {
}
