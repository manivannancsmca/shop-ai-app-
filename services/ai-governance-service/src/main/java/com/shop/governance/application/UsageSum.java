package com.shop.governance.application;

import java.math.BigDecimal;

/** One line of the report. The name is a day, a feature, a model or a customer id. */
public record UsageSum(String name, long answers, long inputTokens, long outputTokens, BigDecimal cost) {
}
