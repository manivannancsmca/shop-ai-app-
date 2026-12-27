package com.shop.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Items of one product that are set aside for one order. */
@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private Long productId;
    private int quantity;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    protected Reservation() {
        // JPA needs an empty constructor
    }

    public Reservation(Long orderId, Long productId, int quantity) {
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.status = ReservationStatus.RESERVED;
    }

    public void markCommitted() {
        this.status = ReservationStatus.COMMITTED;
    }

    public void markShipped() {
        this.status = ReservationStatus.SHIPPED;
    }

    public void markReleased() {
        this.status = ReservationStatus.RELEASED;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public ReservationStatus getStatus() {
        return status;
    }
}
