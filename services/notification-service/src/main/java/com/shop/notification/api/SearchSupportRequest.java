package com.shop.notification.api;

import com.shop.notification.application.ListOptions;
import com.shop.notification.domain.SupportStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** An empty text finds all questions. status is null for all. For the last four, see ListOptions. */
public record SearchSupportRequest(
        @NotNull @Size(max = 200) String text,
        SupportStatus status,
        @NotNull @Min(0) @Max(100000) Integer page,
        @NotNull @Min(1) @Max(100) Integer size,
        LocalDate from,
        LocalDate to,
        String sort,
        Boolean desc) {

    ListOptions options() {
        return new ListOptions(from, to, sort, desc);
    }
}
