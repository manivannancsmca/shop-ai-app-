package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.Coupon;
import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.DeliverySlot;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.Quote;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuoteServiceTest {

    private static final ProductInfo LAPTOP =
            new ProductInfo(1L, "LAP-1042", "Arulon Book 14", "Laptops", new BigDecimal("57990"), "INR");

    private final ProductClient products = mock(ProductClient.class);
    private final StockClient stock = mock(StockClient.class);
    private final QuoteRepository quotes = mock(QuoteRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final CouponService coupons = mock(CouponService.class);
    private final DeliveryService deliveries = mock(DeliveryService.class);
    private final QuoteService service = new QuoteService(products, stock, quotes, orders,
            coupons, deliveries, Duration.ofMinutes(15));

    private final DeliveryAddress address =
            new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");

    @Test
    void usesThePriceFromTheProductService() {
        when(products.getProducts(any())).thenReturn(List.of(LAPTOP));
        when(stock.getStock(any())).thenReturn(List.of(new StockInfo(1L, 5)));
        when(quotes.save(any())).thenAnswer(call -> call.getArgument(0));

        Quote quote = service.createQuote("customer-1", List.of(new RequestedItem(1L, 2)), address, null, null);

        assertEquals(new BigDecimal("115980"), quote.getTotal());
    }

    @Test
    void refusesWhenThereIsNotEnoughStock() {
        when(products.getProducts(any())).thenReturn(List.of(LAPTOP));
        when(stock.getStock(any())).thenReturn(List.of(new StockInfo(1L, 1)));

        assertEquals("NOT_ENOUGH_STOCK", codeFor(List.of(new RequestedItem(1L, 2))));
    }

    @Test
    void refusesAProductThatIsNotPublished() {
        when(products.getProducts(any())).thenReturn(List.of());

        assertEquals("PRODUCT_NOT_AVAILABLE", codeFor(List.of(new RequestedItem(1L, 1))));
    }

    @Test
    void withoutAnAddressItUsesTheOneOfTheLastOrder() {
        when(products.getProducts(any())).thenReturn(List.of(LAPTOP));
        when(stock.getStock(any())).thenReturn(List.of(new StockInfo(1L, 5)));
        when(quotes.save(any())).thenAnswer(call -> call.getArgument(0));
        Order lastOrder = mock(Order.class);
        when(lastOrder.getAddress()).thenReturn(address);
        when(orders.findFirstByCustomerIdOrderByIdDesc("customer-1")).thenReturn(Optional.of(lastOrder));

        Quote quote = service.createQuote("customer-1", List.of(new RequestedItem(1L, 1)), null, null, null);

        assertEquals(address, quote.getAddress());
    }

    @Test
    void withoutAnyAddressThereIsNoQuote() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.createQuote("customer-1", List.of(new RequestedItem(1L, 1)), null, null, null));

        assertEquals("ADDRESS_MISSING", error.getCode());
    }

    @Test
    void theCouponMakesOnlyItsCategoryCheaper() {
        ProductInfo bread = new ProductInfo(2L, "BR-1", "Whole Wheat Bread", "Bakery", new BigDecimal("50"), "INR");
        when(products.getProducts(any())).thenReturn(List.of(LAPTOP, bread));
        when(stock.getStock(any())).thenReturn(List.of(new StockInfo(1L, 5), new StockInfo(2L, 5)));
        when(quotes.save(any())).thenAnswer(call -> call.getArgument(0));
        when(coupons.find("BREAD10")).thenReturn(
                new Coupon("BREAD10", "Bakery", 10, null, BigDecimal.ZERO, 5, null, LocalDate.now().plusDays(1)));
        List<RequestedItem> cart = List.of(new RequestedItem(1L, 1), new RequestedItem(2L, 2));

        CouponPreview preview = service.previewCoupon("customer-1", cart, "BREAD10");
        Quote quote = service.createQuote("customer-1", cart, address, null, "BREAD10");

        assertEquals(new BigDecimal("10.00"), preview.discount()); // 10% of 2 breads
        assertEquals(new BigDecimal("58080.00"), preview.total());
        assertEquals(preview.total(), quote.getTotal());
        assertEquals(List.of(false, true), quote.getItems().stream().map(OrderItem::couponApplies).toList());
    }

    @Test
    void theDeliveryTimeIsCheckedWithThePinCodeOfTheAddress() {
        when(products.getProducts(any())).thenReturn(List.of(LAPTOP));
        when(stock.getStock(any())).thenReturn(List.of(new StockInfo(1L, 5)));
        when(quotes.save(any())).thenAnswer(call -> call.getArgument(0));
        LocalDate day = LocalDate.of(2026, 12, 29);
        DeliverySlot slot = new DeliverySlot(3L, day, 10, 13);
        when(deliveries.check(eq(3L), eq(day), eq("600001"), any())).thenReturn(slot);

        Quote quote = service.createQuote("customer-1", List.of(new RequestedItem(1L, 1)), address,
                new ChosenDelivery(3L, day), null);

        assertEquals(slot, quote.getDelivery());
        assertEquals("Tuesday, 29 December, 10 am to 1 pm", new Order(quote, "key-1").getDeliveryTime());
    }

    private String codeFor(List<RequestedItem> items) {
        return assertThrows(BusinessRuleException.class,
                () -> service.createQuote("customer-1", items, address, null, null)).getCode();
    }
}
