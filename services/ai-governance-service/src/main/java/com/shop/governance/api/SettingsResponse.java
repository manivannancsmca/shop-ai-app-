package com.shop.governance.api;

import com.shop.governance.domain.AiSettings;

import java.math.BigDecimal;

public record SettingsResponse(boolean assistantOn, boolean ordersOn, boolean reviewsOn, boolean buyingOn,
                               long tokensPerCustomer, BigDecimal moneyPerDay,
                               BigDecimal inputPrice, BigDecimal outputPrice, Long version) {

    public static SettingsResponse from(AiSettings settings) {
        return new SettingsResponse(settings.isAssistantOn(), settings.isOrdersOn(), settings.isReviewsOn(),
                settings.isBuyingOn(), settings.getTokensPerCustomer(), settings.getMoneyPerDay(),
                settings.getInputPrice(), settings.getOutputPrice(), settings.getVersion());
    }
}
