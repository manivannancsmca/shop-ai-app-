package com.shop.order.application;

import com.shop.order.domain.DeliveryAddress;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.Quote;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CustomerDataServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderReturnRepository returns = mock(OrderReturnRepository.class);
    private final QuoteRepository quotes = mock(QuoteRepository.class);
    private final CustomerDataService service = new CustomerDataService(orders, returns, quotes);

    private final Order order = new Order(new Quote("ann",
            List.of(new OrderItem(1L, "GRO-1", "Fresh Milk", new BigDecimal("190"), 2, false)),
            new DeliveryAddress("Ann Kumar", "9876543210", "1 Main Street", "Chennai", "600001"), null,
            "INR", Instant.now().plusSeconds(60), null), "key-1");

    @Test
    void theOrderStaysWithoutNameAndAddress() {
        when(orders.findByCustomerId("ann")).thenReturn(List.of(order));

        service.deletePersonalData("ann");

        assertEquals(new DeliveryAddress("Deleted customer", "", "", "", ""), order.getAddress());
        assertEquals("w_deleted w_customer w_fresh w_milk w_gro w_1", order.getSearchText());
        assertEquals(new BigDecimal("380"), order.getTotal());
        verify(quotes).removePersonalData("ann");
    }

    @Test
    void anOpenOrderKeepsItsAddress() {
        when(orders.countByCustomerIdAndStatusNotIn(eq("ann"), any())).thenReturn(1L);

        assertThrows(IllegalStateException.class, () -> service.deletePersonalData("ann"));
        verifyNoInteractions(quotes);
        assertEquals("Ann Kumar", order.getAddress().fullName());
    }
}
