package com.shop.order.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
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
import java.math.RoundingMode;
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

    @Embedded
    private DeliverySlot delivery;

    private String couponCode;
    private BigDecimal discount;
    private BigDecimal total;
    private String currency;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @ElementCollection
    @CollectionTable(name = "order_status_history", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_number")
    private List<StatusChange> history = new ArrayList<>();

    private Instant placedAt;

    /** The words for the search of the admin, see OrderWords. */
    @Column(columnDefinition = "TEXT")
    private String searchText;

    /** Who brings the parcel, and its number there. Empty until the order is shipped. */
    private String courier;
    private String trackingNumber;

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
        this.delivery = quote.getDelivery();
        this.couponCode = quote.getCouponCode();
        this.discount = quote.getDiscount();
        this.total = quote.getTotal();
        this.currency = quote.getCurrency();
        this.placedAt = Instant.now();
        this.searchText = createSearchText();
        changeStatus(OrderStatus.PLACED, "We received your order.");
    }

    public void markStockReserved() {
        if (status != OrderStatus.PLACED) {
            throw new BusinessRuleException("WRONG_ORDER_STATUS", "Stock can be reserved only for a placed order.");
        }
        changeStatus(OrderStatus.STOCK_RESERVED, "Your items are set aside for you.");
    }

    public void confirm() {
        if (status != OrderStatus.STOCK_RESERVED) {
            throw new BusinessRuleException("WRONG_ORDER_STATUS", "Only an order with reserved stock can be confirmed.");
        }
        changeStatus(OrderStatus.CONFIRMED, "Payment received. We are packing your order.");
    }

    public void pack() {
        if (status != OrderStatus.CONFIRMED) {
            throw new BusinessRuleException("WRONG_ORDER_STATUS", "Only a confirmed order can be packed.");
        }
        changeStatus(OrderStatus.PACKED, "Your order is packed. We send it soon.");
    }

    public void ship(String courier, String trackingNumber) {
        if (!isPaidAndStillHere()) {
            throw new BusinessRuleException("WRONG_ORDER_STATUS", "Only a confirmed order can be shipped.");
        }
        this.courier = courier;
        this.trackingNumber = trackingNumber;
        changeStatus(OrderStatus.SHIPPED, "Your order is on its way with " + courier + ".");
    }

    public void markDelivered() {
        if (status != OrderStatus.SHIPPED) {
            throw new BusinessRuleException("WRONG_ORDER_STATUS", "Only a shipped order can be delivered.");
        }
        changeStatus(OrderStatus.DELIVERED, "Your order was delivered.");
    }

    /** A paid order needs a refund. An order that is not paid is simply cancelled. */
    public void cancel(String reason) {
        if (isPaidAndStillHere()) {
            changeStatus(OrderStatus.REFUND_PENDING, reason + " We are sending your money back.");
        } else if (isWaitingForPayment()) {
            changeStatus(OrderStatus.CANCELLED, reason);
        } else {
            throw new BusinessRuleException("ORDER_CANNOT_BE_CANCELLED", "This order can no longer be cancelled.");
        }
    }

    public void markRefunded() {
        String note = "We sent your money back.";
        if (status == OrderStatus.REFUND_PENDING) {
            changeStatus(OrderStatus.REFUNDED, note);
        } else {
            // The payment arrived after the order was cancelled. The order stays cancelled.
            changeStatus(status, note);
        }
    }

    /** The customer deleted the account. The products and the money stay for the bookkeeping. */
    public void removePersonalData() {
        address = new DeliveryAddress("Deleted customer", "", "", "", "");
        searchText = createSearchText(); // it had the name and the phone number too
    }

    public boolean isWaitingForPayment() {
        return status == OrderStatus.PLACED || status == OrderStatus.STOCK_RESERVED;
    }

    private boolean isPaidAndStillHere() {
        return status == OrderStatus.CONFIRMED || status == OrderStatus.PACKED;
    }

    /**
     * What the customer really paid for some pieces of a product. A coupon makes all of its products cheaper by
     * the same percentage. We round down, so all products together are never more than the payment.
     */
    public BigDecimal getPaidPrice(OrderItem item, int quantity) {
        BigDecimal price = item.price().multiply(BigDecimal.valueOf(quantity));
        if (!item.couponApplies()) {
            return price;
        }
        BigDecimal couponTotal = OrderItem.couponTotal(items);
        return price.multiply(couponTotal.subtract(discount)).divide(couponTotal, 2, RoundingMode.DOWN);
    }

    /** Null if the order is not delivered. */
    public Instant getDeliveredAt() {
        for (StatusChange step : history) {
            if (step.status() == OrderStatus.DELIVERED) {
                return step.changedAt();
            }
        }
        return null;
    }

    private String createSearchText() {
        List<String> texts = new ArrayList<>(
                List.of(address.fullName(), address.mobile(), address.city(), address.pinCode()));
        for (OrderItem item : items) {
            texts.add(item.name());
            texts.add(item.sku());
        }
        return OrderWords.toSearchText(texts);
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

    /** Null for the normal delivery with a courier. */
    public DeliverySlot getDelivery() {
        return delivery;
    }

    /** "Tuesday, 29 December, 10 am to 1 pm", or null for the normal delivery. */
    public String getDeliveryTime() {
        return delivery == null ? null : delivery.toText();
    }

    /** Null if there is no coupon. */
    public String getCouponCode() {
        return couponCode;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    /** What the customer pays. */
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

    public String getSearchText() {
        return searchText;
    }

    public String getCourier() {
        return courier;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }
}
