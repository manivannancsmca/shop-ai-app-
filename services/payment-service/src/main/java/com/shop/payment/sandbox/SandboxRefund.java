package com.shop.payment.sandbox;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** A refund of a part of a payment, in the database of the pretend provider. */
@Entity
@Table(name = "sandbox_refunds")
public class SandboxRefund {

    @Id
    private String reference;

    private String paymentReference;
    private BigDecimal amount;

    protected SandboxRefund() {
        // JPA needs an empty constructor
    }

    public SandboxRefund(String reference, String paymentReference, BigDecimal amount) {
        this.reference = reference;
        this.paymentReference = paymentReference;
        this.amount = amount;
    }

    public String getReference() {
        return reference;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
