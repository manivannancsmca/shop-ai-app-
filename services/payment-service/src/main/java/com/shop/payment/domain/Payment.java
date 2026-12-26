package com.shop.payment.domain;

import com.shop.payment.application.SearchQueueListener;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** The payment of one order, and its rules. */
@Entity
@EntityListeners(SearchQueueListener.class)
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private String customerId;

    /**
     * We create this id and send it with every call to the provider. The provider makes only one
     * payment per reference, so calling again can never charge the customer twice.
     */
    private String reference;

    private BigDecimal amount;
    private String currency;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private Instant startedAt;

    protected Payment() {
        // JPA needs an empty constructor
    }

    public Payment(Long orderId, String customerId, BigDecimal amount, String currency) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.reference = UUID.randomUUID().toString();
        this.amount = amount;
        this.currency = currency;
        this.status = PaymentStatus.NEW;
    }

    public boolean canBePaid() {
        return status == PaymentStatus.NEW || status == PaymentStatus.STARTED || status == PaymentStatus.UNKNOWN;
    }

    /** The customer is going to the payment page. */
    public void start() {
        if (!canBePaid()) {
            throw new BusinessRuleException("PAYMENT_NOT_POSSIBLE", "This order cannot be paid. Its payment is " + status + ".");
        }
        status = PaymentStatus.STARTED;
        startedAt = Instant.now();
    }

    /** The provider did not answer, so we do not know what happened there. */
    public void markUnknown() {
        if (status == PaymentStatus.STARTED) {
            status = PaymentStatus.UNKNOWN;
        }
    }

    public void succeed() {
        status = PaymentStatus.SUCCEEDED;
    }

    public void fail() {
        status = PaymentStatus.FAILED;
    }

    public void cancel() {
        status = PaymentStatus.CANCELLED;
    }

    public void requestRefund() {
        status = PaymentStatus.REFUND_PENDING;
    }

    /** The order was cancelled: always the full amount. For one returned product see Refund. */
    public void markRefunded() {
        if (status != PaymentStatus.REFUND_PENDING) {
            throw new BusinessRuleException("REFUND_NOT_POSSIBLE", "There is no open refund for this payment.");
        }
        status = PaymentStatus.REFUNDED;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getReference() {
        return reference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }
}
