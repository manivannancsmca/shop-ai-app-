package com.shop.notification.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FollowUpRequest(
        @NotBlank(message = "Please write your message.")
        @Size(max = 1000, message = "Please use at most 1000 letters.") String text) {
}
