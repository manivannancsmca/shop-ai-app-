package com.shop.payment.razorpay;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Connects our payment with its order at Razorpay. */
@Entity
@Table(name = "razorpay_orders")
public class RazorpayOrder {

    @Id
    private String reference;

    @Column(updatable = false) // two clicks at the same moment: the first one stays
    private String razorpayOrderId;

    protected RazorpayOrder() {
        // JPA needs an empty constructor
    }

    public RazorpayOrder(String reference, String razorpayOrderId) {
        this.reference = reference;
        this.razorpayOrderId = razorpayOrderId;
    }

    public String getReference() {
        return reference;
    }

    public String getRazorpayOrderId() {
        return razorpayOrderId;
    }
}
