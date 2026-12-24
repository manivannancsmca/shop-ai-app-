package com.shop.order.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CouponTest {

    private static final LocalDate TOMORROW = LocalDate.now().plusDays(1);

    private final Coupon coupon = new Coupon("SAVE10", 10, new BigDecimal("1000"), 5, TOMORROW);

    @Test
    void theOrderMustReachTheMinimum() {
        assertEquals("COUPON_MINIMUM_NOT_REACHED", codeFor(coupon, "999.99"));
        assertDoesNotThrow(() -> coupon.check(new BigDecimal("1000")));
    }

    @Test
    void aStoppedOrOldCouponIsNotValid() {
        Coupon old = new Coupon("OLD10", 10, BigDecimal.ZERO, 5, LocalDate.now().minusDays(2));
        assertEquals("COUPON_NOT_VALID", codeFor(old, "5000"));

        coupon.stop();
        assertEquals("COUPON_NOT_VALID", codeFor(coupon, "5000"));
        coupon.start();
        assertDoesNotThrow(() -> coupon.check(new BigDecimal("5000")));
    }

    @Test
    void theQuoteAndTheOrderHaveTheLowerTotal() {
        Order order = order(coupon, item(1L, "2199", 2), item(2L, "0.55", 1));

        assertEquals(new BigDecimal("439.85"), order.getDiscount()); // 10% of 4398.55, rounded down
        assertEquals(new BigDecimal("3958.70"), order.getTotal());
        assertEquals(new BigDecimal("4398.55"), order.getItemsTotal());
        assertEquals("SAVE10", order.getCouponCode());
    }

    @Test
    void aReturnPaysBackOnlyWhatTheCustomerPaid() {
        OrderItem mouse = item(1L, "333.33", 1);
        OrderItem cable = item(2L, "333.33", 1);
        OrderItem charger = item(3L, "333.35", 1);
        Order order = order(new Coupon("SAVE33", 33, BigDecimal.ZERO, 5, TOMORROW), mouse, cable, charger);

        BigDecimal all = order.getPaidPrice(mouse, 1).add(order.getPaidPrice(cable, 1)).add(order.getPaidPrice(charger, 1));

        assertEquals(new BigDecimal("223.33"), order.getPaidPrice(mouse, 1)); // 333.33 minus 33%
        assertEquals(-1, all.compareTo(order.getTotal().add(new BigDecimal("0.01")))); // never more than the payment
    }

    @Test
    void withoutACouponAReturnPaysBackTheFullPrice() {
        OrderItem mouse = item(1L, "1299", 2);

        assertEquals(new BigDecimal("2598"), order(null, mouse).getPaidPrice(mouse, 2));
    }

    private String codeFor(Coupon coupon, String total) {
        return assertThrows(BusinessRuleException.class, () -> coupon.check(new BigDecimal(total))).getCode();
    }

    private Order order(Coupon coupon, OrderItem... items) {
        DeliveryAddress address = new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");
        return new Order(new Quote("customer-1", List.of(items), address, "INR", Instant.now().plusSeconds(900), coupon), "key-1");
    }

    private OrderItem item(Long productId, String price, int quantity) {
        return new OrderItem(productId, "SKU-" + productId, "Product " + productId, new BigDecimal(price), quantity);
    }
}
