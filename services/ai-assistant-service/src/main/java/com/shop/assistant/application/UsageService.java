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

    /** If the customer stopped the answer, we still count the tokens, because the model worked. Then we end. */
    public void record(Customer customer, String feature, ModelResult result) {
        allowanceService.addUsedTokens(customer, result.usedTokens());
        usagePublisher.publish(customer.id(), feature, result);
        if (result.stopped()) {
            throw new AnswerStoppedException();
        }
    }
}
