package com.shop.governance.api;

import com.shop.governance.application.SettingsService;
import com.shop.governance.application.UsageService;
import com.shop.governance.domain.AiSettings;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Only for ai-assistant-service. It asks every few seconds. The gateway does not forward /internal. */
@RestController
public class InternalSettingsController {

    /** The assistant gets only what it needs. It does not know prices or money. */
    public record AssistantSettings(boolean assistantOn, boolean ordersOn, boolean reviewsOn, boolean buyingOn,
                                    long tokensPerCustomer) {
    }

    private final SettingsService settingsService;
    private final UsageService usageService;

    public InternalSettingsController(SettingsService settingsService, UsageService usageService) {
        this.settingsService = settingsService;
        this.usageService = usageService;
    }

    @GetMapping("/internal/ai/settings")
    public AssistantSettings settings() {
        AiSettings settings = settingsService.get();
        return new AssistantSettings(settings.mayAnswer(usageService.getSpentToday()), settings.isOrdersOn(),
                settings.isReviewsOn(), settings.isBuyingOn(), settings.getTokensPerCustomer());
    }
}
