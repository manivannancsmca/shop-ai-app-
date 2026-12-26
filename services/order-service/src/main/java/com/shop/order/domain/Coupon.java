package com.shop.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * A code that makes an order cheaper, by some percent or by a fixed amount. After it is created, an admin
 * can only stop it or start it again. For another discount, the admin creates a new coupon.
 */
@Entity
@Table(name = "coupons")
public class Coupon {

    private static final ZoneId SHOP_TIME = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;
    private String customerId; // null: for all customers
    private String category;   // null: for all products
    private Integer percent;   // null for a fixed amount
    private BigDecimal amount; // null for a percentage
    private BigDecimal minimumTotal;
    private int maxUses;
    private LocalDate firstDay; // null: valid at once
    private LocalDate lastDay;
    private boolean active;

    @Version
    private Long version;

    protected Coupon() {
        // JPA needs an empty constructor
    }

    /** Give a percent or an amount, and null for the other one. category and firstDay can be null. */
    public Coupon(String code, String category, Integer percent, BigDecimal amount, BigDecimal minimumTotal,
                  int maxUses, LocalDate firstDay, LocalDate lastDay) {
        if ((percent == null) == (amount == null)) {
            throw new BusinessRuleException("COUPON_DISCOUNT_WRONG",
                    "A coupon needs a percentage or a fixed amount, but not both.");
        }
        // The minimum order is higher than the discount, so there is always something to pay
        if (amount != null && amount.compareTo(minimumTotal) >= 0) {
            throw new BusinessRuleException("COUPON_AMOUNT_TOO_HIGH",
                    "The minimum order must be higher than the discount.");
        }
        if (firstDay != null && firstDay.isAfter(lastDay)) {
            throw new BusinessRuleException("COUPON_DAYS_WRONG", "The first day must not be after the last day.");
        }
        this.code = code;
        this.category = category;
        this.percent = percent;
        this.amount = amount;
        this.minimumTotal = minimumTotal;
        this.maxUses = maxUses;
        this.firstDay = firstDay;
        this.lastDay = lastDay;
        this.active = true;
    }

    /** Only this customer can use the coupon. Call it before the coupon is saved. */
    public void reserveFor(String customerId) {
        this.customerId = customerId;
    }

    public boolean canBeUsedBy(String customerId) {
        return this.customerId == null || this.customerId.equals(customerId);
    }

    public boolean isFor(String productCategory) {
        return category == null || category.equals(productCategory);
    }

    /** couponTotal: what the products of this coupon cost, see OrderItem.couponTotal. */
    public void check(BigDecimal couponTotal) {
        LocalDate today = LocalDate.now(SHOP_TIME);
        if (!active || today.isAfter(lastDay)) {
            throw new BusinessRuleException("COUPON_NOT_VALID", "The coupon " + code + " is not valid.");
        }
        if (firstDay != null && today.isBefore(firstDay)) {
            throw new BusinessRuleException("COUPON_NOT_STARTED",
                    "The coupon " + code + " starts on " + DAY.format(firstDay) + ".");
        }
        if (category != null && couponTotal.signum() == 0) {
            throw new BusinessRuleException("COUPON_WRONG_CATEGORY",
                    "The coupon " + code + " is only for products from " + category + ".");
        }
        if (couponTotal.compareTo(minimumTotal) < 0) {
            String minimum = "₹" + minimumTotal.stripTrailingZeros().toPlainString();
            throw new BusinessRuleException("COUPON_MINIMUM_NOT_REACHED", category == null
                    ? "The coupon " + code + " is for orders of at least " + minimum + "."
                    : "The coupon " + code + " needs at least " + minimum + " of products from " + category + ".");
        }
    }

    /** Call check() first. A percentage is rounded down, so there is always something to pay. */
    public BigDecimal calculateDiscount(BigDecimal couponTotal) {
        if (amount != null) {
            return amount;
        }
        return couponTotal.multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.DOWN);
    }

    public void stop() {
        this.active = false;
    }

    public void start() {
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    /** Null if the coupon is for all customers. */
    public String getCustomerId() {
        return customerId;
    }

    /** Null if the coupon is for all products. */
    public String getCategory() {
        return category;
    }

    /** Null if the coupon has a fixed amount. */
    public Integer getPercent() {
        return percent;
    }

    /** Null if the coupon has a percentage. */
    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getMinimumTotal() {
        return minimumTotal;
    }

    public int getMaxUses() {
        return maxUses;
    }

    /** Null if the coupon was valid at once. */
    public LocalDate getFirstDay() {
        return firstDay;
    }

    public LocalDate getLastDay() {
        return lastDay;
    }

    public boolean isActive() {
        return active;
    }

    public Long getVersion() {
        return version;
    }
}
