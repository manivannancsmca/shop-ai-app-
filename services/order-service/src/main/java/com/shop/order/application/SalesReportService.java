package com.shop.order.application;

import com.shop.order.application.SalesReport.Day;
import com.shop.order.application.SalesReport.Totals;
import com.shop.order.application.SalesRepository.OrderLine;
import com.shop.order.application.VisitRepository.VisitCount;
import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.ShopTime;
import com.shop.order.domain.TrafficSource;
import com.shop.order.domain.VisitStep;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Counts the orders and the visits of some days. The database loads the lines, and Java adds them up. */
@Service
public class SalesReportService {

    /** The customer paid, and we did not send the money back. Only these orders are a sale. */
    private static final List<OrderStatus> PAID =
            List.of(OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.DELIVERED);

    private static final int LONGEST_REPORT = 366; // days
    private static final int BEST_SELLERS = 20;

    private final SalesRepository salesRepository;
    private final VisitRepository visitRepository;

    public SalesReportService(SalesRepository salesRepository, VisitRepository visitRepository) {
        this.salesRepository = salesRepository;
        this.visitRepository = visitRepository;
    }

    public void countVisit(VisitStep step, TrafficSource source) {
        visitRepository.addOne(ShopTime.today(), step, source);
    }

    /** Both days are included. */
    @Transactional(readOnly = true)
    public SalesReport create(LocalDate from, LocalDate to) {
        long length = ChronoUnit.DAYS.between(from, to) + 1;
        if (length < 1 || length > LONGEST_REPORT) {
            throw new BusinessRuleException("WRONG_PERIOD",
                    "Choose a first and a last day, with at most " + LONGEST_REPORT + " days.");
        }
        List<OrderLine> orders = findOrders(from, to);
        List<VisitCount> visits = visitRepository.count(from, to);

        LocalDate previousFrom = from.minusDays(length);
        LocalDate previousTo = from.minusDays(1);
        Totals previous = addUp(previousFrom, previousTo, findOrders(previousFrom, previousTo),
                visitRepository.count(previousFrom, previousTo));

        return new SalesReport(from, to, "INR", addUp(from, to, orders, visits), previous,
                groupByDay(from, to, orders),
                orders.stream().collect(Collectors.groupingBy(OrderLine::status, Collectors.counting())),
                visits.stream().filter(visit -> visit.step() == VisitStep.VISIT)
                        .collect(Collectors.toMap(VisitCount::source, VisitCount::total)),
                salesRepository.findBestSellers(ShopTime.startOf(from), ShopTime.startOf(to.plusDays(1)), PAID,
                        Limit.of(BEST_SELLERS)));
    }

    private List<OrderLine> findOrders(LocalDate from, LocalDate to) {
        return salesRepository.findOrders(ShopTime.startOf(from), ShopTime.startOf(to.plusDays(1)));
    }

    private Totals addUp(LocalDate from, LocalDate to, List<OrderLine> orders, List<VisitCount> visits) {
        List<OrderLine> paid = onlyPaid(orders);
        BigDecimal revenue = getRevenue(paid);
        BigDecimal averageOrder = paid.isEmpty() ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(paid.size()), 2, RoundingMode.HALF_UP);
        int newCustomers = salesRepository
                .findNewCustomers(ShopTime.startOf(from), ShopTime.startOf(to.plusDays(1)), PAID).size();

        return new Totals(revenue, orders.size(), paid.size(), averageOrder, countCustomers(paid), newCustomers,
                countVisits(visits, VisitStep.VISIT),
                countVisits(visits, VisitStep.PRODUCT_VIEW),
                countVisits(visits, VisitStep.ADD_TO_CART));
    }

    /** Also the days without an order, because the chart needs every day. */
    private List<Day> groupByDay(LocalDate from, LocalDate to, List<OrderLine> orders) {
        Map<LocalDate, List<OrderLine>> ordersOfDay = orders.stream()
                .collect(Collectors.groupingBy(order -> ShopTime.toDay(order.placedAt())));
        return from.datesUntil(to.plusDays(1)).map(day -> {
            List<OrderLine> ofThisDay = ordersOfDay.getOrDefault(day, List.of());
            List<OrderLine> paid = onlyPaid(ofThisDay);
            return new Day(day, getRevenue(paid), ofThisDay.size(), paid.size(), countCustomers(paid));
        }).toList();
    }

    private List<OrderLine> onlyPaid(List<OrderLine> orders) {
        return orders.stream().filter(order -> PAID.contains(order.status())).toList();
    }

    private BigDecimal getRevenue(List<OrderLine> paid) {
        return paid.stream().map(OrderLine::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** A customer with three orders counts once. */
    private long countCustomers(List<OrderLine> paid) {
        return paid.stream().map(OrderLine::customerId).distinct().count();
    }

    private long countVisits(List<VisitCount> visits, VisitStep step) {
        return visits.stream().filter(visit -> visit.step() == step).mapToLong(VisitCount::total).sum();
    }
}
