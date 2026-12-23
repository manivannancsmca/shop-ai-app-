package com.shop.order.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** An order and its rules. The status can change only through the methods of this class. */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String quoteId;
    private String customerId;

    /** The browser sends the same key again when the customer clicks twice. */
    private String idempotencyKey;

    @ElementCollection
    @CollectionTable(name = "order_items", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_number")
    private List<OrderItem> items = new ArrayList<>();

    @Embedded
    private DeliveryAddress address;

    private BigDecimal total;
    private String currency;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @ElementCollection
    @CollectionTable(name = "order_status_history", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_number")
    private List<StatusChange> history = new ArrayList<>();

    private Instant placedAt;

    /** Stops two changes at the same moment, for example "cancel" and "stock reserved". */
    @Version
    private Long version;

    protected Order() {
        // JPA needs an empty constructor
    }

    /** Copies everything from the quote, so the customer pays exactly the quoted price. */
    public Order(Quote quote, String idempotencyKey) {
        this.quoteId = quote.getId();
        this.customerId = quote.getCustomerId();
        this.idempotencyKey = idempotencyKey;
        this.items.addAll(quote.getItems());
        this.address = quote.getAddress();
        this.total = quote.getTotal();
        this.currency = quote.getCurrency();
        this.placedAt = Instant.now();
        changeStatus(OrderStatus.PLACED, "We received your order.");
    }

    public void markStockReserved() {
        if (status != OrderStatus.PLACED) {
            throw new BusinessRuleException("WRONG_ORDER_STATUS", "Stock can be reserved only for a placed order.");
        }
        changeStatus(OrderStatus.STOCK_RESERVED, "Your items are set aside for you.");
    }

    public void cancel(String reason) {
        if (!canBeCancelled()) {
            throw new BusinessRuleException("ORDER_CANNOT_BE_CANCELLED", "This order can no longer be cancelled.");
        }
        changeStatus(OrderStatus.CANCELLED, reason);
    }

    public boolean canBeCancelled() {
        return status == OrderStatus.PLACED || status == OrderStatus.STOCK_RESERVED;
    }

    private void changeStatus(OrderStatus newStatus, String note) {
        this.status = newStatus;
        this.history.add(new StatusChange(newStatus, note, Instant.now()));
    }

    /** The number the customer sees, for example KD-10001. */
    public String getOrderNumber() {
        return "KD-" + id;
    }

    public Long getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public DeliveryAddress getAddress() {
        return address;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getCurrency() {
        return currency;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public List<StatusChange> getHistory() {
        return history;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }
}
