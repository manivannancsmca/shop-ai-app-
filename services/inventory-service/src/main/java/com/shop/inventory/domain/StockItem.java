package com.shop.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** How many pieces of one product we have. The available number can never go below zero. */
@Entity
@Table(name = "stock_items")
public class StockItem {

    @Id
    private Long productId;

    private String sku;
    private String name;
    private long productVersion;
    private int available;
    private int reserved;

    /** False if the admin retired the product. */
    private boolean sold;

    protected StockItem() {
        // JPA needs an empty constructor
    }

    /** A new product starts with no stock. An admin adds it later. */
    public StockItem(Long productId, String sku, String name, long productVersion) {
        this.productId = productId;
        this.sku = sku;
        this.name = name;
        this.productVersion = productVersion;
        this.available = 0;
        this.reserved = 0;
        this.sold = true;
    }

    /** An older event can arrive late. It must not bring the old name back. The same event twice changes nothing. */
    public void update(String name, long productVersion, boolean sold) {
        if (productVersion >= this.productVersion) {
            this.name = name;
            this.productVersion = productVersion;
            this.sold = sold;
        }
    }

    public boolean hasEnough(int quantity) {
        return available >= quantity;
    }

    /** Sets items aside for an order: they move from available to reserved. */
    public void reserve(int quantity) {
        if (!hasEnough(quantity)) {
            throw new BusinessRuleException("NOT_ENOUGH_STOCK", "Not enough stock for " + name + ".");
        }
        available = available - quantity;
        reserved = reserved + quantity;
    }

    /** The order was cancelled: the items move back from reserved to available. */
    public void release(int quantity) {
        reserved = reserved - quantity;
        available = available + quantity;
    }

    /** The items left our warehouse, so we do not have them any more. */
    public void ship(int quantity) {
        reserved = reserved - quantity;
    }

    /** An admin adds items (for example +10) or removes items (for example -2). */
    public void adjust(int change) {
        if (available + change < 0) {
            throw new BusinessRuleException("NOT_ENOUGH_STOCK",
                    "Only " + available + " available. You cannot remove more than that.");
        }
        available = available + change;
    }

    public Long getProductId() {
        return productId;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public int getAvailable() {
        return available;
    }

    public int getReserved() {
        return reserved;
    }

    public boolean isSold() {
        return sold;
    }
}
