package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** What a customer can do with a payment. */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final PaymentUpdateService paymentUpdateService;
    private final PaymentProvider paymentProvider;

    public PaymentService(PaymentRepository paymentRepository, PaymentUpdateService paymentUpdateService,
                          PaymentProvider paymentProvider) {
        this.paymentRepository = paymentRepository;
        this.paymentUpdateService = paymentUpdateService;
        this.paymentProvider = paymentProvider;
    }

    public Payment getPayment(String customerId, Long orderId) {
        return paymentRepository.findByOrderIdAndCustomerId(orderId, customerId)
                .orElseThrow(() -> new NotFoundException("There is no payment for order " + orderId + "."));
    }

    /**
     * Returns where the customer pays. The customer can call this again if something went wrong.
     * No @Transactional: we must not keep a database connection busy while we wait for the provider.
     */
    public PaymentPage startPayment(String customerId, Long orderId) {
        Payment payment = getPayment(customerId, orderId);
        paymentUpdateService.markStarted(orderId); // checks that this order can be paid
        try {
            return paymentProvider.createPayment(payment.getReference(), payment.getAmount(), payment.getCurrency());
        } catch (ProviderUnavailableException exception) {
            paymentUpdateService.markUnknown(orderId);
            throw exception;
        }
    }

    /**
     * The website says "maybe it is paid now". We never believe the browser: we ask the provider.
     * If the provider does not answer, PaymentJob asks again a moment later.
     */
    public Payment checkPayment(String customerId, Long orderId) {
        Payment payment = getPayment(customerId, orderId);
        if (payment.getStartedAt() == null || payment.getStatus() == PaymentStatus.SUCCEEDED) {
            return payment; // nothing to ask
        }
        try {
            paymentUpdateService.saveResult(payment.getReference(), paymentProvider.getStatus(payment.getReference()));
        } catch (ProviderUnavailableException exception) {
            log.warn("Order {}: could not ask for the result. PaymentJob asks again", orderId, exception);
        }
        return getPayment(customerId, orderId);
    }
}
