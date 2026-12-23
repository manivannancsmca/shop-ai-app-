package com.shop.payment.sandbox;

import com.shop.payment.application.ProviderStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** A payment in the database of the pretend provider. */
@Entity
@Table(name = "sandbox_payments")
public class SandboxPayment {

    @Id
    private String reference;

    private BigDecimal amount;
    private String currency;

    @Enumerated(EnumType.STRING)
    private ProviderStatus status;

    protected SandboxPayment() {
        // JPA needs an empty constructor
    }

    public SandboxPayment(String reference, BigDecimal amount, String currency) {
        this.reference = reference;
        this.amount = amount;
        this.currency = currency;
        this.status = ProviderStatus.PENDING;
    }

    public void setStatus(ProviderStatus status) {
        this.status = status;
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

    public ProviderStatus getStatus() {
        return status;
    }
}
