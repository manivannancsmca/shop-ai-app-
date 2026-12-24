package com.shop.order.api;

import jakarta.validation.constraints.NotNull;

/** The version of the return that the admin has read. */
public record VersionRequest(@NotNull Long version) {
}
