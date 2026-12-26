package com.shop.payment.infrastructure;

import com.shop.payment.application.PaymentIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Brings new and changed payments to the search. */
@Component
public class PaymentIndexJob {

    private static final Logger log = LoggerFactory.getLogger(PaymentIndexJob.class);
    private static final Duration PAUSE = Duration.ofSeconds(30);
    // All jobs of this service share one thread. After these rounds, PaymentJob can send refunds
    private static final int MAX_ROUNDS = 20;

    private final PaymentIndexService paymentIndexService;
    private Instant pauseUntil = Instant.MIN;

    public PaymentIndexJob(PaymentIndexService paymentIndexService) {
        this.paymentIndexService = paymentIndexService;
    }

    @Scheduled(fixedDelayString = "1s")
    public void copyPayments() {
        if (Instant.now().isBefore(pauseUntil)) {
            return;
        }
        try {
            paymentIndexService.createIndexIfMissing();
            int rounds = 1;
            while (paymentIndexService.copyNext() && rounds < MAX_ROUNDS) {
                rounds++;
            }
        } catch (RuntimeException exception) {
            pauseUntil = Instant.now().plus(PAUSE);
            log.warn("Could not update the search of the payments. We try again in {} seconds. Problem: {}",
                    PAUSE.toSeconds(), exception.getMessage());
        }
    }
}
