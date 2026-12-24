package com.shop.payment.infrastructure;

import com.shop.payment.application.PaymentProvider;
import com.shop.payment.application.PaymentRepository;
import com.shop.payment.application.PaymentUpdateService;
import com.shop.payment.application.RefundRepository;
import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import com.shop.payment.domain.RefundStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Finishes payments and refunds when something went wrong the first time. */
@Component
public class PaymentJob {

    private static final Logger log = LoggerFactory.getLogger(PaymentJob.class);

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final PaymentUpdateService paymentUpdateService;
    private final PaymentProvider paymentProvider;

    public PaymentJob(PaymentRepository paymentRepository, RefundRepository refundRepository,
                      PaymentUpdateService paymentUpdateService, PaymentProvider paymentProvider) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.paymentUpdateService = paymentUpdateService;
        this.paymentProvider = paymentProvider;
    }

    /**
     * A webhook can get lost. So we ask the provider about every payment that started
     * more than 1 minute ago and has no result. We also ask about cancelled ones,
     * because the customer may have paid at the last moment. After one day we stop asking.
     */
    @Scheduled(fixedDelayString = "30s")
    public void askForMissingResults() {
        List<PaymentStatus> open = List.of(PaymentStatus.STARTED, PaymentStatus.UNKNOWN, PaymentStatus.CANCELLED);
        Instant oneDayAgo = Instant.now().minus(Duration.ofDays(1));
        Instant oneMinuteAgo = Instant.now().minus(Duration.ofMinutes(1));

        for (Payment payment : paymentRepository.findByStatusInAndStartedAtBetween(open, oneDayAgo, oneMinuteAgo)) {
            try {
                paymentUpdateService.saveResult(
                        payment.getReference(), paymentProvider.getStatus(payment.getReference()));
            } catch (RuntimeException exception) {
                log.warn("Could not check the payment of order {}. We try again later", payment.getOrderId(), exception);
            }
        }
    }

    /** If a refund does not work, it stays REFUND_PENDING and we try again in 10 seconds. */
    @Scheduled(fixedDelayString = "10s")
    public void sendRefunds() {
        for (Payment payment : paymentRepository.findByStatus(PaymentStatus.REFUND_PENDING)) {
            try {
                paymentProvider.refund(payment.getReference());
                paymentUpdateService.markRefunded(payment.getReference());
            } catch (RuntimeException exception) {
                log.warn("Could not refund order {}. We try again later", payment.getOrderId(), exception);
            }
        }
    }

    /** The same for returned products. */
    @Scheduled(fixedDelayString = "10s")
    public void sendReturnRefunds() {
        for (Refund refund : refundRepository.findByStatus(RefundStatus.PENDING)) {
            try {
                paymentProvider.refundPart(
                        refund.getPayment().getReference(), refund.getReference(), refund.getAmount());
                paymentUpdateService.markReturnRefunded(refund.getId());
            } catch (RuntimeException exception) {
                log.warn("Could not refund return {}. We try again later", refund.getReturnId(), exception);
            }
        }
    }
}
