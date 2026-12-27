package com.shop.order.application;

import com.shop.order.application.OrderReturnRepository.ReturnedProduct;
import com.shop.order.domain.ReturnStatus;
import com.shop.order.domain.ShopTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Shows the admin which products come back. The database counts each product, and Java adds the products up. */
@Service
public class ReturnReportService {

    private static final int MOST_RETURNED = 20;

    private final OrderReturnRepository returnRepository;

    public ReturnReportService(OrderReturnRepository returnRepository) {
        this.returnRepository = returnRepository;
    }

    /** Both days are included. */
    @Transactional(readOnly = true)
    public ReturnReport create(LocalDate from, LocalDate to) {
        ReportPeriod.check(from, to);
        Instant start = ShopTime.startOf(from);
        Instant end = ShopTime.startOf(to.plusDays(1));

        List<ReturnedProduct> products = returnRepository.countProducts(ReturnStatus.REFUNDED, start, end);
        return new ReturnReport(from, to, "INR",
                returnRepository.countRequested(start, end),
                returnRepository.countChanged(ReturnStatus.REFUSED, start, end),
                products.stream().mapToLong(ReturnedProduct::returns).sum(),
                products.stream().mapToLong(ReturnedProduct::pieces).sum(),
                products.stream().mapToLong(ReturnedProduct::damagedPieces).sum(),
                products.stream().map(ReturnedProduct::refundedMoney).reduce(BigDecimal.ZERO, BigDecimal::add),
                products.stream().limit(MOST_RETURNED).toList());
    }
}
