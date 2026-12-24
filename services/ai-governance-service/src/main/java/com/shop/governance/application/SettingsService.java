package com.shop.governance.application;

import com.shop.governance.domain.AiSettings;
import com.shop.governance.domain.BusinessRuleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class SettingsService {

    private static final Logger log = LoggerFactory.getLogger(SettingsService.class);

    private final AiSettingsRepository settingsRepository;

    public SettingsService(AiSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    @Transactional(readOnly = true)
    public AiSettings get() {
        return settingsRepository.findById(AiSettings.ID).orElseThrow(); // Flyway created this row
    }

    /** adminId is only for the log: later we want to know who switched the assistant off. */
    @Transactional
    public AiSettings change(ChangeSettings change, String adminId) {
        AiSettings settings = get();
        if (!settings.getVersion().equals(change.version())) {
            throw new BusinessRuleException("STALE_VERSION",
                    "Someone else changed the settings. Load them again and retry.");
        }
        settings.changeSwitches(change.assistantOn(), change.ordersOn(), change.reviewsOn(), change.buyingOn());
        settings.changeLimits(change.tokensPerCustomer(), change.moneyPerDay());
        settings.changePrices(change.inputPrice(), change.outputPrice());
        log.info("Admin {} changed the AI settings: {}", adminId, change);
        return settingsRepository.saveAndFlush(settings); // now the answer has the new version
    }

    /** All settings together. A form always sends everything. */
    public record ChangeSettings(boolean assistantOn, boolean ordersOn, boolean reviewsOn, boolean buyingOn,
                                 long tokensPerCustomer, BigDecimal moneyPerDay,
                                 BigDecimal inputPrice, BigDecimal outputPrice, Long version) {
    }
}
