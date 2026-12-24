package com.shop.governance.application;

import java.math.BigDecimal;
import java.util.List;

public record UsageReport(BigDecimal spentToday, BigDecimal moneyPerDay, int usedPercent, List<UsageSum> days,
                          List<UsageSum> features, List<UsageSum> models, List<UsageSum> customers) {
}
