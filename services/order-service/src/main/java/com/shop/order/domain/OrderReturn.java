package com.shop.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A customer sends one product of an order back. The order itself stays DELIVERED,
 * because the customer may keep the other products.
 */
@Entity
@Table(name = "order_returns")
public class OrderReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private String customerId;
    private Long productId;
    private String productName;
    private int quantity;
    private BigDecimal refundAmount;
    private String currency;

    /** Why the customer sends it back. */
    private String reason;

    @Enumerated(EnumType.STRING)
    private ReturnStatus status;

    /** Why the shop refused it. Empty in all other cases. */
    private String answer;

    /** How the parcel comes back to us. Both are null until the customer tells us. */
    private String courier;
    private String trackingNumber;

    /** Pieces that arrived, but we cannot sell them again. */
    private int damagedQuantity;

    private Instant requestedAt;
    private Instant updatedAt;

    @Version
    private Long version;

    protected OrderReturn() {
        // JPA needs an empty constructor
    }

    /** The customer gets back what they paid, not the price of today. */
    public OrderReturn(Order order, OrderItem item, int quantity, String reason) {
        if (quantity > item.quantity()) {
            throw new BusinessRuleException("TOO_MANY_ITEMS", "You bought only " + item.quantity() + " of this product.");
        }
        this.orderId = order.getId();
        this.customerId = order.getCustomerId();
        this.productId = item.productId();
        this.productName = item.name();
        this.quantity = quantity;
        this.refundAmount = order.getPaidPrice(item, quantity);
        this.currency = order.getCurrency();
        this.reason = reason;
        this.requestedAt = Instant.now();
        changeStatus(ReturnStatus.REQUESTED);
    }

    public void accept() {
        if (status != ReturnStatus.REQUESTED) {
            throw new BusinessRuleException("WRONG_RETURN_STATUS", "Only a new return can be accepted.");
        }
        changeStatus(ReturnStatus.ACCEPTED);
    }

    /** An admin can also say no after the parcel arrived, for example because the product is broken. */
    public void refuse(String answer) {
        if (status != ReturnStatus.REQUESTED && status != ReturnStatus.ACCEPTED) {
            throw new BusinessRuleException("WRONG_RETURN_STATUS", "This return can no longer be refused.");
        }
        this.answer = answer;
        changeStatus(ReturnStatus.REFUSED);
    }

    /** The status stays ACCEPTED. The customer can call this again to correct a wrong number. */
    public void markSent(String courier, String trackingNumber) {
        if (status != ReturnStatus.ACCEPTED) {
            throw new BusinessRuleException("WRONG_RETURN_STATUS", "You can send the parcel only for an accepted return.");
        }
        this.courier = courier;
        this.trackingNumber = trackingNumber;
        this.updatedAt = Instant.now();
    }

    /** The customer keeps the product. When the parcel is on its way, it is too late. */
    public void checkCanBeCancelled() {
        if (status != ReturnStatus.REQUESTED && status != ReturnStatus.ACCEPTED) {
            throw new BusinessRuleException("WRONG_RETURN_STATUS", "This return can no longer be cancelled.");
        }
        if (trackingNumber != null) {
            throw new BusinessRuleException("PARCEL_ALREADY_SENT",
                    "You already sent the parcel, so this return can no longer be cancelled.");
        }
    }

    /**
     * The product is back in our warehouse. The customer gets the full refund, also for damaged pieces.
     * If the damage is the fault of the customer, the admin refuses the return.
     */
    public void receive(int damagedQuantity) {
        if (status != ReturnStatus.ACCEPTED) {
            throw new BusinessRuleException("WRONG_RETURN_STATUS", "Only an accepted return can arrive.");
        }
        if (damagedQuantity > quantity) {
            throw new BusinessRuleException("TOO_MANY_ITEMS", "The customer returned only " + quantity + " of this product.");
        }
        this.damagedQuantity = damagedQuantity;
        changeStatus(ReturnStatus.REFUND_PENDING);
    }

    public void markRefunded() {
        if (status != ReturnStatus.REFUND_PENDING) {
            throw new BusinessRuleException("WRONG_RETURN_STATUS", "There is no open refund for this return.");
        }
        changeStatus(ReturnStatus.REFUNDED);
    }

    private void changeStatus(ReturnStatus newStatus) {
        this.status = newStatus;
        this.updatedAt = Instant.now();
    }

    /** The number the customer writes on the parcel, for example R-12. */
    public String getReturnNumber() {
        return "R-" + id;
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

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getReason() {
        return reason;
    }

    public ReturnStatus getStatus() {
        return status;
    }

    public String getAnswer() {
        return answer;
    }

    /** Null if the customer did not tell us. */
    public String getCourier() {
        return courier;
    }

    /** Null if the customer did not tell us. */
    public String getTrackingNumber() {
        return trackingNumber;
    }

    public int getDamagedQuantity() {
        return damagedQuantity;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    /**
     * The customer deleted the account. The reason is free text, so it can say anything about the customer.
     * With the tracking number, the courier could find the name and the address.
     */
    public void removePersonalData() {
        reason = "Deleted";
        courier = null;
        trackingNumber = null;
    }
}
