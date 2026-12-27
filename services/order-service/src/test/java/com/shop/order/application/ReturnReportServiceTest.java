package com.shop.order.application;

import com.shop.order.application.OrderReturnRepository.ReturnedProduct;
import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.ReturnStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReturnReportServiceTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 3);
    private static final Instant START = Instant.parse("2026-11-30T18:30:00Z"); // midnight in India
    private static final Instant END = Instant.parse("2026-12-03T18:30:00Z");

    private final OrderReturnRepository returns = mock(OrderReturnRepository.class);
    private final ReturnReportService service = new ReturnReportService(returns);

    @Test
    void theTotalsAreTheSumOfAllProducts() {
        when(returns.countProducts(ReturnStatus.REFUNDED, START, END)).thenReturn(List.of(
                new ReturnedProduct(1L, "Milk", 2, 5, 1, new BigDecimal("150.50")),
                new ReturnedProduct(2L, "Bread", 1, 1, 0, new BigDecimal("40"))));
        when(returns.countRequested(START, END)).thenReturn(4L);
        when(returns.countChanged(ReturnStatus.REFUSED, START, END)).thenReturn(1L);

        ReturnReport report = service.create(FROM, TO);

        assertEquals(4, report.requested());
        assertEquals(1, report.refused());
        assertEquals(3, report.refunded());
        assertEquals(6, report.pieces());
        assertEquals(1, report.damagedPieces());
        assertEquals(new BigDecimal("190.50"), report.refundedMoney());
    }

    @Test
    void theListIsShortButTheTotalsCountEveryProduct() {
        when(returns.countProducts(ReturnStatus.REFUNDED, START, END)).thenReturn(LongStream.rangeClosed(1, 25)
                .mapToObj(id -> new ReturnedProduct(id, "Product " + id, 1, 1, 0, BigDecimal.TEN)).toList());

        ReturnReport report = service.create(FROM, TO);

        assertEquals(20, report.products().size());
        assertEquals(25, report.refunded());
        assertEquals(new BigDecimal("250"), report.refundedMoney());
    }

    @Test
    void theLastDayIsNotBeforeTheFirst() {
        assertEquals("WRONG_PERIOD",
                assertThrows(BusinessRuleException.class, () -> service.create(TO, FROM)).getCode());
    }
}
