package com.shop.payment.domain;

import com.shop.payment.application.SearchQueueListener;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** The money for one returned product. One payment can have several refunds. */
@Entity
@EntityListeners(SearchQueueListener.class)
@Table(name = "refunds")
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "payment_id")
    private Payment payment;

    private Long returnId;

    /** As for a payment: the provider does each reference only once, so we can safely try again. */
    private String reference;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private RefundStatus status;

    private Instant createdAt;

    protected Refund() {
        // JPA needs an empty constructor
    }

    public Refund(Payment payment, Long returnId, BigDecimal amount) {
        this.payment = payment;
        this.returnId = returnId;
        this.reference = UUID.randomUUID().toString();
        this.amount = amount;
        this.status = RefundStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void markDone() {
        status = RefundStatus.DONE;
    }

    public Long getId() {
        return id;
    }

    public Payment getPayment() {
        return payment;
    }

    public Long getReturnId() {
        return returnId;
    }

    public String getReference() {
        return reference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public RefundStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
