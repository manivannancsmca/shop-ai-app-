package com.shop.rag.api;

import jakarta.validation.constraints.NotNull;

public record VersionRequest(@NotNull Integer version) {
}
