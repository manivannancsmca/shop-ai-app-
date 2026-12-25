package com.shop.governance.application;

import com.shop.events.AiUsageEvent;
import com.shop.governance.domain.AiSettings;
import com.shop.governance.domain.AiUsage;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

/** Saves what the AI model did, and adds it up for the admin. */
@Service
public class UsageService {

    private static final ZoneId SHOP_TIME = ZoneId.of("Asia/Kolkata"); // the same as in ai-assistant-service

    private static final int MAX_CUSTOMERS = 10; // the admin wants to see only who uses the most

    private final AiUsageRepository usageRepository;
    private final SettingsService settingsService;

    public UsageService(AiUsageRepository usageRepository, SettingsService settingsService) {
        this.usageRepository = usageRepository;
        this.settingsService = settingsService;
    }

    @Transactional
    public void save(AiUsageEvent event) {
        if (usageRepository.existsById(event.getEventId())) {
            return; // Kafka can deliver an event twice
        }
        BigDecimal cost = settingsService.get().calculateCost(event.getInputTokens(), event.getOutputTokens());
        LocalDate day = LocalDate.ofInstant(event.getOccurredAt(), SHOP_TIME);
        usageRepository.save(new AiUsage(event, day, cost));
    }

    @Transactional(readOnly = true)
    public BigDecimal getSpentToday() {
        return usageRepository.getCostOf(LocalDate.now(SHOP_TIME));
    }

    @Transactional(readOnly = true)
    public int getUsedPercentToday() {
        return settingsService.get().getUsedPercent(getSpentToday());
    }

    /** 1 day means only today. */
    @Transactional(readOnly = true)
    public UsageReport getReport(int days) {
        LocalDate firstDay = LocalDate.now(SHOP_TIME).minusDays(days - 1);
        AiSettings settings = settingsService.get();
        BigDecimal spentToday = getSpentToday();
        return new UsageReport(spentToday, settings.getMoneyPerDay(), settings.getUsedPercent(spentToday),
                usageRepository.sumByDay(firstDay),
                usageRepository.sumByFeature(firstDay),
                usageRepository.sumByModel(firstDay),
                usageRepository.sumByCustomer(firstDay, Limit.of(MAX_CUSTOMERS)));
    }
}
