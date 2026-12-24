package com.shop.assistant.application;

import org.springframework.stereotype.Service;

/**
 * We count every answer of the model twice. Redis is fast, and stops a customer who asks too much.
 * ai-governance-service keeps the numbers forever, for the admin.
 */
@Service
public class UsageService {

    private final AllowanceService allowanceService;
    private final UsagePublisher usagePublisher;

    public UsageService(AllowanceService allowanceService, UsagePublisher usagePublisher) {
        this.allowanceService = allowanceService;
        this.usagePublisher = usagePublisher;
    }

    public void record(String customerId, String feature, ModelResult result) {
        allowanceService.addUsedTokens(customerId, result.usedTokens());
        usagePublisher.publish(customerId, feature, result);
    }
}
