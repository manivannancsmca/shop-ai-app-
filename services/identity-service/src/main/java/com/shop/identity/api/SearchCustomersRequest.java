package com.shop.identity.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** An empty text finds all customers. */
public record SearchCustomersRequest(
        @NotNull @Size(max = 200) String text,
        @NotNull Boolean onlyBlocked,
        @NotNull @Min(0) @Max(100000) Integer page,
        @NotNull @Min(1) @Max(100) Integer size) {
}
