package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import org.springframework.stereotype.Service;

/** What a customer can do with a payment. */
@Service
public class PaymentService {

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
     * Returns the address of the payment page. The customer can call this again if something went wrong.
     * No @Transactional: we must not keep a database connection busy while we wait for the provider.
     */
    public String startPayment(String customerId, Long orderId) {
        Payment payment = getPayment(customerId, orderId);
        paymentUpdateService.markStarted(orderId); // checks that this order can be paid
        try {
            return paymentProvider.createPayment(payment.getReference(), payment.getAmount(), payment.getCurrency());
        } catch (ProviderUnavailableException exception) {
            paymentUpdateService.markUnknown(orderId);
            throw exception;
        }
    }
}
