package com.shop.order.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** A price offer. It never changes after it is created. */
@Entity
@Table(name = "quotes")
public class Quote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String customerId;

    @ElementCollection
    @CollectionTable(name = "quote_items", joinColumns = @JoinColumn(name = "quote_id"))
    @OrderColumn(name = "line_number")
    private List<OrderItem> items = new ArrayList<>();

    @Embedded
    private DeliveryAddress address;

    private String couponCode;
    private BigDecimal discount;
    private BigDecimal total;
    private String currency;
    private Instant expiresAt;

    protected Quote() {
        // JPA needs an empty constructor
    }

    /** The server calculates the total. We never accept a total from the browser. The coupon can be null. */
    public Quote(String customerId, List<OrderItem> items, DeliveryAddress address,
                 String currency, Instant expiresAt, Coupon coupon) {
        this.customerId = customerId;
        this.items.addAll(items);
        this.address = address;
        this.currency = currency;
        this.expiresAt = expiresAt;
        this.total = BigDecimal.ZERO;
        for (OrderItem item : items) {
            this.total = this.total.add(item.lineTotal());
        }
        this.discount = BigDecimal.ZERO;
        if (coupon != null) {
            this.couponCode = coupon.getCode();
            this.discount = coupon.calculateDiscount(total);
            this.total = total.subtract(discount);
        }
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public DeliveryAddress getAddress() {
        return address;
    }

    /** Null if there is no coupon. */
    public String getCouponCode() {
        return couponCode;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    /** What the products cost without the coupon. */
    public BigDecimal getItemsTotal() {
        return total.add(discount);
    }

    /** What the customer pays. */
    public BigDecimal getTotal() {
        return total;
    }

    public String getCurrency() {
        return currency;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
