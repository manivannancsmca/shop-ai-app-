package com.shop.assistant.application;

import com.shop.assistant.domain.Guardrail;
import com.shop.assistant.domain.RatingReason;

/** Tells ai-governance-service what went wrong, so the admin can see it. We never say who the customer was. */
public interface SafetyPublisher {

    /** blockedAnswer is what the model wrote, or null if there is nothing. */
    void guardrailTriggered(Guardrail guardrail, String question, String blockedAnswer);

    void answerWasHelpful(String answerId);

    /** Nobody complained about it. A person checks it, to see how good our answers really are. */
    void answerWasPicked(String question, String answer);

    void answerWasNotHelpful(String answerId, RatingReason reason, String question, String answer);
}
