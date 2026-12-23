package com.shop.productcommand.api;

import jakarta.validation.constraints.NotNull;

/** Used by publish and retire, which only need the version. */
public record VersionRequest(@NotNull Long version) {
}
