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

/**
 * A code that makes an order some percent cheaper. After it is created, an admin can only stop it
 * or start it again. For another discount, the admin creates a new coupon.
 */
@Entity
@Table(name = "coupons")
public class Coupon {

    private static final ZoneId SHOP_TIME = ZoneId.of("Asia/Kolkata");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;
    private int percent;
    private BigDecimal minimumTotal;
    private int maxUses;
    private LocalDate lastDay;
    private boolean active;

    @Version
    private Long version;

    protected Coupon() {
        // JPA needs an empty constructor
    }

    public Coupon(String code, int percent, BigDecimal minimumTotal, int maxUses, LocalDate lastDay) {
        this.code = code;
        this.percent = percent;
        this.minimumTotal = minimumTotal;
        this.maxUses = maxUses;
        this.lastDay = lastDay;
        this.active = true;
    }

    /** itemsTotal: what the products cost without the coupon. */
    public void check(BigDecimal itemsTotal) {
        if (!active || LocalDate.now(SHOP_TIME).isAfter(lastDay)) {
            throw new BusinessRuleException("COUPON_NOT_VALID", "The coupon " + code + " is not valid.");
        }
        if (itemsTotal.compareTo(minimumTotal) < 0) {
            throw new BusinessRuleException("COUPON_MINIMUM_NOT_REACHED", "The coupon " + code
                    + " is for orders of at least ₹" + minimumTotal.stripTrailingZeros().toPlainString() + ".");
        }
    }

    /** Rounded down, so there is always something to pay. */
    public BigDecimal calculateDiscount(BigDecimal itemsTotal) {
        return itemsTotal.multiply(BigDecimal.valueOf(percent))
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

    public int getPercent() {
        return percent;
    }

    public BigDecimal getMinimumTotal() {
        return minimumTotal;
    }

    public int getMaxUses() {
        return maxUses;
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
