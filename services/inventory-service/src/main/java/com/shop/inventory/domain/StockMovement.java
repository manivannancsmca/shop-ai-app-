package com.shop.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** One stock change made by an admin, or by a returned product. */
@Entity
@Table(name = "stock_movements")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private StockItem stockItem;

    private int quantityChange;

    @Enumerated(EnumType.STRING)
    private AdjustmentReason reason;

    private Instant createdAt;

    protected StockMovement() {
        // JPA needs an empty constructor
    }

    public StockMovement(StockItem stockItem, int quantityChange, AdjustmentReason reason) {
        this.stockItem = stockItem;
        this.quantityChange = quantityChange;
        this.reason = reason;
        this.createdAt = Instant.now();
    }

    public StockItem getStockItem() {
        return stockItem;
    }

    public int getQuantityChange() {
        return quantityChange;
    }

    public AdjustmentReason getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
