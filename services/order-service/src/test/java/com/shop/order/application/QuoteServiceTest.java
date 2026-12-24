package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.Order;
import com.shop.order.domain.Quote;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuoteServiceTest {

    private static final ProductInfo LAPTOP =
            new ProductInfo(1L, "LAP-1042", "Arulon Book 14", new BigDecimal("57990"), "INR");

    private final ProductClient products = mock(ProductClient.class);
    private final StockClient stock = mock(StockClient.class);
    private final QuoteRepository quotes = mock(QuoteRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final QuoteService service = new QuoteService(products, stock, quotes, orders,
            mock(CouponService.class), Duration.ofMinutes(15));

    private final DeliveryAddress address =
            new DeliveryAddress("Test Customer", "9876543210", "1 Main Street", "Chennai", "600001");

    @Test
    void usesThePriceFromTheProductService() {
        when(products.getProducts(any())).thenReturn(List.of(LAPTOP));
        when(stock.getStock(any())).thenReturn(List.of(new StockInfo(1L, 5)));
        when(quotes.save(any())).thenAnswer(call -> call.getArgument(0));

        Quote quote = service.createQuote("customer-1", List.of(new RequestedItem(1L, 2)), address, null);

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

        Quote quote = service.createQuote("customer-1", List.of(new RequestedItem(1L, 1)), null, null);

        assertEquals(address, quote.getAddress());
    }

    @Test
    void withoutAnyAddressThereIsNoQuote() {
        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.createQuote("customer-1", List.of(new RequestedItem(1L, 1)), null, null));

        assertEquals("ADDRESS_MISSING", error.getCode());
    }

    private String codeFor(List<RequestedItem> items) {
        return assertThrows(BusinessRuleException.class,
                () -> service.createQuote("customer-1", items, address, null)).getCode();
    }
}
