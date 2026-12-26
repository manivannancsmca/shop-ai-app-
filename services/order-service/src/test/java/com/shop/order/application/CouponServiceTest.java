package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.Coupon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CouponServiceTest {

    private static final BigDecimal TOTAL = new BigDecimal("5000");

    private final CouponRepository coupons = mock(CouponRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final CouponService service = new CouponService(coupons, orders);

    @BeforeEach
    void oneCouponForTwoCustomers() {
        Coupon coupon = new Coupon("SAVE10", 10, null, BigDecimal.ZERO, 2, null, LocalDate.now().plusDays(1));
        when(coupons.findByCode("SAVE10")).thenReturn(Optional.of(coupon));
    }

    @Test
    void smallLettersAndSpacesAreFine() {
        assertEquals("SAVE10", service.check(" save10 ", "customer-1", TOTAL).getCode());
    }

    @Test
    void anUnknownCodeIsNotValid() {
        assertEquals("COUPON_NOT_VALID", codeFor("SAVE99"));
    }

    @Test
    void eachCustomerCanUseItOnce() {
        when(orders.existsByCustomerIdAndCouponCodeAndStatusNotIn(eq("customer-1"), eq("SAVE10"), any())).thenReturn(true);

        assertEquals("COUPON_ALREADY_USED", codeFor("SAVE10"));
    }

    @Test
    void afterTheLastUseItIsUsedUp() {
        when(orders.countByCouponCodeAndStatusNotIn(eq("SAVE10"), any())).thenReturn(2L);

        assertEquals("COUPON_USED_UP", codeFor("SAVE10"));
    }

    @Test
    void theCodeIsSavedInCapitalLetters() {
        when(coupons.save(any())).thenAnswer(call -> call.getArgument(0));

        Coupon coupon = service.create("diwali", 20, null, BigDecimal.ZERO, 100, null, LocalDate.now());

        assertEquals("DIWALI", coupon.getCode());
    }

    private String codeFor(String code) {
        return assertThrows(BusinessRuleException.class, () -> service.check(code, "customer-1", TOTAL)).getCode();
    }
}
