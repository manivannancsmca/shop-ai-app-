package com.shop.order.application;

import com.shop.order.application.SalesRepository.OrderLine;
import com.shop.order.application.VisitRepository.VisitCount;
import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.TrafficSource;
import com.shop.order.domain.VisitStep;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SalesReportServiceTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 3);
    private static final Instant START = Instant.parse("2026-11-30T18:30:00Z"); // midnight in India

    private final SalesRepository orders = mock(SalesRepository.class); // finds nothing, if a test does not say more
    private final VisitRepository visits = mock(VisitRepository.class);
    private final SalesReportService service = new SalesReportService(orders, visits);

    @Test
    void onlyPaidOrdersAreRevenue() {
        ordersAre(order("anna", OrderStatus.DELIVERED, "100"), order("anna", OrderStatus.CONFIRMED, "50"),
                order("ben", OrderStatus.CANCELLED, "999"), order("ben", OrderStatus.REFUNDED, "999"));

        SalesReport report = service.create(FROM, TO);

        assertEquals(new BigDecimal("150"), report.totals().revenue());
        assertEquals(new BigDecimal("75.00"), report.totals().averageOrder());
        assertEquals(4, report.totals().orders());
        assertEquals(2, report.totals().purchases());
        assertEquals(1, report.totals().customers()); // Anna bought twice
        assertEquals(1L, report.statuses().get(OrderStatus.CANCELLED));
    }

    @Test
    void theChartHasEveryDay() {
        // 20:00 in London is already the next day in India
        ordersAre(new OrderLine("anna", OrderStatus.CONFIRMED, new BigDecimal("80"), Instant.parse("2026-12-01T20:00:00Z")));

        List<SalesReport.Day> days = service.create(FROM, TO).days();

        assertEquals(3, days.size());
        assertEquals(BigDecimal.ZERO, days.get(0).revenue());
        assertEquals(LocalDate.of(2026, 12, 2), days.get(1).day());
        assertEquals(new BigDecimal("80"), days.get(1).revenue());
    }

    @Test
    void comparesWithTheSameNumberOfDaysBefore() {
        Instant threeDaysBefore = Instant.parse("2026-11-27T18:30:00Z");
        when(orders.findOrders(threeDaysBefore, START)).thenReturn(List.of(order("ben", OrderStatus.SHIPPED, "40")));

        SalesReport report = service.create(FROM, TO);

        assertEquals(new BigDecimal("40"), report.previous().revenue());
        assertEquals(BigDecimal.ZERO, report.totals().averageOrder()); // no order, and no division by zero
    }

    @Test
    void countsTheStepsAndTheSourcesOfVisits() {
        when(visits.count(FROM, TO)).thenReturn(List.of(
                new VisitCount(VisitStep.VISIT, TrafficSource.DIRECT, 7),
                new VisitCount(VisitStep.VISIT, TrafficSource.SEARCH, 3),
                new VisitCount(VisitStep.PRODUCT_VIEW, TrafficSource.SEARCH, 2)));

        SalesReport report = service.create(FROM, TO);

        assertEquals(10, report.totals().visits());
        assertEquals(2, report.totals().productViews());
        assertEquals(Map.of(TrafficSource.DIRECT, 7L, TrafficSource.SEARCH, 3L), report.sources());
    }

    @Test
    void aWrongPeriodIsRefused() {
        assertThrows(BusinessRuleException.class, () -> service.create(TO, FROM));
        assertThrows(BusinessRuleException.class, () -> service.create(FROM, FROM.plusYears(2)));
    }

    private void ordersAre(OrderLine... lines) {
        when(orders.findOrders(eq(START), any())).thenReturn(List.of(lines));
    }

    private OrderLine order(String customerId, OrderStatus status, String total) {
        return new OrderLine(customerId, status, new BigDecimal(total), Instant.parse("2026-12-01T10:00:00Z"));
    }
}
