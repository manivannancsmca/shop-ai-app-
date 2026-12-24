package com.shop.governance.api;

import com.shop.governance.application.SettingsService.ChangeSettings;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** The switches are "Boolean" and not "boolean". So a forgotten switch is an error, and not "off". */
public record SettingsRequest(
        @NotNull Boolean assistantOn,
        @NotNull Boolean ordersOn,
        @NotNull Boolean reviewsOn,
        @NotNull Boolean buyingOn,
        @NotNull @Min(1000) @Max(10_000_000) Long tokensPerCustomer,
        @NotNull @DecimalMin("1") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal moneyPerDay,
        @NotNull @DecimalMin("0") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal inputPrice,
        @NotNull @DecimalMin("0") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal outputPrice,
        @NotNull Long version) {

    public ChangeSettings toChange() {
        return new ChangeSettings(assistantOn, ordersOn, reviewsOn, buyingOn, tokensPerCustomer, moneyPerDay,
                inputPrice, outputPrice, version);
    }
}
