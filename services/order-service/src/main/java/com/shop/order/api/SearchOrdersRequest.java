package com.shop.order.api;

import com.shop.order.application.ListOptions;
import com.shop.order.domain.OrderStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** The status can be null: then all orders are searched. For the last four, see ListOptions. */
public record SearchOrdersRequest(
        @NotBlank @Size(max = 100) String text,
        OrderStatus status,
        @Min(0) int page,
        @Min(1) @Max(100) int size,
        LocalDate from,
        LocalDate to,
        String sort,
        Boolean desc) {

    ListOptions options() {
        return new ListOptions(from, to, sort, desc);
    }
}
