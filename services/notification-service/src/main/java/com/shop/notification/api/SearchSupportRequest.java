package com.shop.notification.api;

import com.shop.notification.domain.SupportStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** An empty text finds all questions. status is null for all. */
public record SearchSupportRequest(
        @NotNull @Size(max = 200) String text,
        SupportStatus status,
        @NotNull @Min(0) @Max(100000) Integer page,
        @NotNull @Min(1) @Max(100) Integer size) {
}
