package com.shop.payment.razorpay;

import com.shop.payment.application.PaymentProvider;
import com.shop.payment.infrastructure.HttpPaymentProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/** Chooses the payment company: Razorpay if its keys are in infra\.env, otherwise the pretend provider. */
@Configuration
public class RazorpayConfig {

    @Bean
    @Primary // the other classes ask for a PaymentProvider and get this one
    public PaymentProvider paymentProvider(RazorpaySettings settings, RazorpayClient client,
                                           RazorpayOrderRepository repository, HttpPaymentProvider pretendProvider) {
        if (settings.isOn()) {
            return new RazorpayPaymentProvider(client, repository, settings.getKeyId(), pretendProvider);
        }
        return pretendProvider;
    }
}
