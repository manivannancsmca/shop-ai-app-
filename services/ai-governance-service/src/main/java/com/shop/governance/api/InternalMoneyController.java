package com.shop.governance.api;

import com.shop.governance.application.UsageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** For notification-service only. It sends an email to the admins at 50%, 80% and 100%. */
@RestController
public class InternalMoneyController {

    public record AiMoney(int usedPercent) {
    }

    private final UsageService usageService;

    public InternalMoneyController(UsageService usageService) {
        this.usageService = usageService;
    }

    @GetMapping("/internal/ai/money")
    public AiMoney money() {
        return new AiMoney(usageService.getUsedPercentToday());
    }
}
