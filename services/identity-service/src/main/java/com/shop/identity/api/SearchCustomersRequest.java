package com.shop.identity.api;

import com.shop.identity.application.ListOptions;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** An empty text finds all customers. For the last four, see ListOptions. */
public record SearchCustomersRequest(
        @NotNull @Size(max = 200) String text,
        @NotNull Boolean onlyBlocked,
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
