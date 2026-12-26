package com.shop.order.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CouponTest {

    private static final LocalDate TOMORROW = LocalDate.now().plusDays(1);

    private final Coupon coupon = new Coupon("SAVE10", null, 10, null, new BigDecimal("1000"), 5, null, TOMORROW);

    @Test
    void theOrderMustReachTheMinimum() {
        assertEquals("COUPON_MINIMUM_NOT_REACHED", codeFor(coupon, "999.99"));
        assertDoesNotThrow(() -> coupon.check(new BigDecimal("1000")));
    }

    @Test
    void aStoppedOrOldCouponIsNotValid() {
        Coupon old = new Coupon("OLD10", null, 10, null, BigDecimal.ZERO, 5, null, LocalDate.now().minusDays(2));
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
        assertEquals("SAVE10", order.getCouponCode());
    }

    @Test
    void aReturnPaysBackOnlyWhatTheCustomerPaid() {
        OrderItem mouse = item(1L, "333.33", 1);
        OrderItem cable = item(2L, "333.33", 1);
        OrderItem charger = item(3L, "333.35", 1);
        Order order = order(new Coupon("SAVE33", null, 33, null, BigDecimal.ZERO, 5, null, TOMORROW), mouse, cable, charger);

        BigDecimal all = order.getPaidPrice(mouse, 1).add(order.getPaidPrice(cable, 1)).add(order.getPaidPrice(charger, 1));

        assertEquals(new BigDecimal("223.33"), order.getPaidPrice(mouse, 1)); // 333.33 minus 33%
        assertEquals(-1, all.compareTo(order.getTotal().add(new BigDecimal("0.01")))); // never more than the payment
    }

    @Test
    void aFixedAmountMakesEveryProductCheaper() {
        OrderItem mouse = item(1L, "500", 1);
        OrderItem cable = item(2L, "250", 2);
        Order order = order(fixedAmount("200", "500"), mouse, cable);

        assertEquals(new BigDecimal("800"), order.getTotal());
        assertEquals(new BigDecimal("400.00"), order.getPaidPrice(mouse, 1));
        assertEquals(new BigDecimal("200.00"), order.getPaidPrice(cable, 1));
    }

    @Test
    void thereIsAlwaysSomethingToPay() {
        assertEquals("COUPON_AMOUNT_TOO_HIGH", createError(() -> fixedAmount("200", "200")));
        assertDoesNotThrow(() -> fixedAmount("200", "200.01"));
    }

    @Test
    void aCouponHasAPercentageOrAnAmount() {
        BigDecimal amount = new BigDecimal("200");
        BigDecimal minimum = new BigDecimal("500");

        assertEquals("COUPON_DISCOUNT_WRONG",
                createError(() -> new Coupon("BOTH", null, 10, amount, minimum, 5, null, TOMORROW)));
        assertEquals("COUPON_DISCOUNT_WRONG",
                createError(() -> new Coupon("NONE", null, null, null, minimum, 5, null, TOMORROW)));
    }

    @Test
    void aCouponCanStartLater() {
        // Two days, because India can already have the next day
        LocalDate start = LocalDate.now().plusDays(2);
        Coupon later = new Coupon("LATER10", null, 10, null, BigDecimal.ZERO, 5, start, start);
        Coupon started = new Coupon("NOW10", null, 10, null, BigDecimal.ZERO, 5, LocalDate.now(), TOMORROW);

        assertEquals("COUPON_NOT_STARTED", codeFor(later, "5000"));
        assertDoesNotThrow(() -> started.check(new BigDecimal("5000")));
        assertEquals("COUPON_DAYS_WRONG",
                createError(() -> new Coupon("WRONG10", null, 10, null, BigDecimal.ZERO, 5, start, TOMORROW)));
    }

    @Test
    void aCouponForOneCategoryLooksOnlyAtItsProducts() {
        Coupon fruit = new Coupon("FRUIT10", "Fruits & Vegetables", 10, null, new BigDecimal("100"), 5, null, TOMORROW);
        assertTrue(fruit.isFor("Fruits & Vegetables"));
        assertFalse(fruit.isFor("Bakery"));
        assertTrue(coupon.isFor("Bakery")); // no category: for all products

        assertEquals("COUPON_WRONG_CATEGORY", codeFor(fruit, "0"));
        assertEquals("COUPON_MINIMUM_NOT_REACHED", codeFor(fruit, "99"));

        OrderItem apples = item(1L, "200", 1);
        OrderItem bread = new OrderItem(2L, "SKU-2", "Bread", new BigDecimal("50"), 2, false);
        Order order = order(fruit, apples, bread);

        assertEquals(new BigDecimal("20.00"), order.getDiscount());
        assertEquals(new BigDecimal("280.00"), order.getTotal());
        assertEquals(new BigDecimal("180.00"), order.getPaidPrice(apples, 1));
        assertEquals(new BigDecimal("100"), order.getPaidPrice(bread, 2)); // a return pays back the full price
    }

    @Test
    void withoutACouponAReturnPaysBackTheFullPrice() {
        OrderItem mouse = new OrderItem(1L, "SKU-1", "Mouse", new BigDecimal("1299"), 2, false);

        assertEquals(new BigDecimal("2598"), order(null, mouse).getPaidPrice(mouse, 2));
    }

    private Coupon fixedAmount(String amount, String minimumTotal) {
        return new Coupon("MINUS", null, null, new BigDecimal(amount), new BigDecimal(minimumTotal), 5, null, TOMORROW);
    }

    private String createError(Executable create) {
        return assertThrows(BusinessRuleException.class, create).getCode();
    }

    private String codeFor(Coupon coupon, String total) {
        return assertThrows(BusinessRuleException.class, () -> coupon.check(new BigDecimal(total))).getCode();
    }

    private Order order(Coupon coupon, OrderItem... items) {
        DeliveryAddress address = new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");
        return new Order(new Quote("customer-1", List.of(items), address, null, "INR", Instant.now().plusSeconds(900), coupon), "key-1");
    }

    private OrderItem item(Long productId, String price, int quantity) {
        return new OrderItem(productId, "SKU-" + productId, "Product " + productId, new BigDecimal(price), quantity, true);
    }
}
