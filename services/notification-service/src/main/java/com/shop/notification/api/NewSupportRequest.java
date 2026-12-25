package com.shop.notification.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** kadaiAnswer is null if the customer did not come from "Ask Kadai". */
public record NewSupportRequest(
        @NotBlank(message = "Please write your question.")
        @Size(max = 1000, message = "Please use at most 1000 letters.") String text,
        @Size(max = 2000, message = "Please use at most 2000 letters.") String kadaiAnswer) {
}
