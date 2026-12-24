package com.shop.order.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The customer reads the answer in an email. */
public record RefuseReturnRequest(
        @NotNull Long version,
        @NotBlank(message = "Please tell the customer why.") @Size(max = 500) String answer) {
}
