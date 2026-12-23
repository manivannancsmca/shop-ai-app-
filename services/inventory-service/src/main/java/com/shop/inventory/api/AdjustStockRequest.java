package com.shop.inventory.api;

import com.shop.inventory.domain.AdjustmentReason;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** change = how many to add (10) or remove (-2). */
public record AdjustStockRequest(
        @NotNull @Min(-100000) @Max(100000) Integer change,
        @NotNull AdjustmentReason reason) {
}
