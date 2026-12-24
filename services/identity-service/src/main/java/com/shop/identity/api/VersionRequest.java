package com.shop.identity.api;

import jakarta.validation.constraints.NotNull;

/** The version of the customer that the admin has read. */
public record VersionRequest(@NotNull Long version) {
}
