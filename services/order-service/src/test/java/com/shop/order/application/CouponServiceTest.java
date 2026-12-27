package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.Coupon;
import com.shop.order.domain.OrderItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CouponServiceTest {

    private static final List<OrderItem> ITEMS =
            List.of(new OrderItem(1L, "GRO-1", "Fresh Milk", new BigDecimal("5000"), 1, true));

    private final CouponRepository coupons = mock(CouponRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final ProductClient products = mock(ProductClient.class);
    private final CouponService service = new CouponService(coupons, orders, products);

    @BeforeEach
    void oneCouponForTwoCustomers() {
        Coupon coupon = new Coupon("SAVE10", null, 10, null, BigDecimal.ZERO, 2, null, LocalDate.now().plusDays(1));
        when(coupons.findByCode("SAVE10")).thenReturn(Optional.of(coupon));
    }

    @Test
    void smallLettersAndSpacesAreFine() {
        assertEquals("SAVE10", service.find(" save10 ").getCode());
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

        Coupon coupon = service.create("diwali", "", " ", 20, null, BigDecimal.ZERO, 100, null, LocalDate.now());

        assertEquals("DIWALI", coupon.getCode());
        assertNull(coupon.getCategory()); // an empty category means all products
        assertNull(coupon.getCustomerId()); // the same for the customer
        verifyNoInteractions(products); // a coupon for all products needs no other service
    }

    @Test
    void theCategoryIsSavedAsTheShopWritesIt() {
        when(products.getCategoryNames()).thenReturn(List.of("Bakery", "Dairy & Eggs"));
        when(coupons.save(any())).thenAnswer(call -> call.getArgument(0));

        assertEquals("Dairy & Eggs", createFor(" dairy & eggs ").getCategory());
    }

    @Test
    void aCouponForAnUnknownCategoryIsNotSaved() {
        when(products.getCategoryNames()).thenReturn(List.of("Bakery"));

        BusinessRuleException exception = assertThrows(BusinessRuleException.class, () -> createFor("Bakary"));

        assertEquals("COUPON_CATEGORY_UNKNOWN", exception.getCode());
        verify(coupons, never()).save(any());
    }

    private Coupon createFor(String category) {
        return service.create("FRESH10", null, category, 10, null, BigDecimal.ZERO, 100, null, LocalDate.now());
    }

    @Test
    void onlyTheRightCustomerCanUseAPersonalCoupon() {
        Coupon personal = new Coupon("SORRY200", null, 10, null, BigDecimal.ZERO, 1, null, LocalDate.now().plusDays(1));
        personal.reserveFor("customer-2");
        when(coupons.findByCode("SORRY200")).thenReturn(Optional.of(personal));

        assertEquals("COUPON_NOT_VALID", codeFor("SORRY200")); // this is customer-1
        assertDoesNotThrow(() -> service.check(personal, "customer-2", ITEMS));
    }

    private String codeFor(String code) {
        return assertThrows(BusinessRuleException.class,
                () -> service.check(service.find(code), "customer-1", ITEMS)).getCode();
    }
}
